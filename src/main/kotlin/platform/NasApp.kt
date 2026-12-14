package platform

import dsl.AppScope
import dsl.argocd.Applications
import dsl.networking.ServiceRef
import dsl.render
import dsl.sealedsecrets.SealedKey
import dsl.sealedsecrets.SealedSecretRef

/**
 * An app of the NAS. What other apps use from it (its Services, a provider, a login…) are plain
 * values outside [declare], known before anything renders, so the apps can be listed in any order.
 * They must not read other apps' members, which would tie the apps' initialization together; other
 * apps are only referenced inside [declare].
 */
abstract class NasApp(val name: String, val namespace: Namespace) {
  internal val declaredServices = mutableListOf<ServiceRef>()

  /** Service `<name>[-<purpose>]` on [port], which [declare] must emit. */
  protected fun service(port: Int, purpose: String? = null): ServiceRef =
      ServiceRef(listOfNotNull(name, purpose).joinToString("-"), port, namespace.value)
          .also(declaredServices::add)

  /** SealedSecret `<name>[-<purpose>]-sealed-secret`, for another app that mounts it by name. */
  protected fun sealedSecret(
      keys: Collection<SealedKey>,
      purpose: String? = null,
      clusterWide: Boolean = false,
  ) = SealedSecretRef(name, purpose, keys, clusterWide)

  /**
   * Emits the app's objects. Only [Nas] calls it; [cluster] is for apps that collect from others.
   */
  abstract fun AppScope.declare(cluster: Cluster)
}

/** Every app of the render, for the ones that gather what the others contribute. */
class Cluster internal constructor(val apps: List<NasApp>) {
  inline fun <reified T> all(): List<T> = apps.filterIsInstance<T>()
}

/** The app that syncs all the others: it gets one Argo CD Application per app of the render. */
interface AppOfApps

/**
 * Renders the NAS: every app of [apps], with the [NasPolicies], plus the Argo CD Application that
 * syncs each one from its directory of the `manifests` branch. The apps may come in any order:
 * whatever one needs from another is known before anything renders.
 */
fun Nas(vararg apps: NasApp) =
    render(NasPolicies) {
      val cluster = Cluster(apps.toList())
      val scopes = apps.map { app ->
        App(app.name, app.namespace) {
          with(app) { declare(cluster) }
          this
        }
      }
      val emitted =
          scopes
              .flatMap { scope ->
                scope.objects
                    .filter { it.kind == "Service" }
                    .map { scope.namespace to it.metadata.name }
              }
              .toSet()
      val missing =
          apps.flatMap { it.declaredServices }.filterNot { (it.namespace to it.name) in emitted }
      check(missing.isEmpty()) { "Services declared but never emitted: ${missing.map { it.name }}" }
      Applications(
          argocd = apps.single { it is AppOfApps }.name,
          repoUrl = "https://github.com/DanielRamosAcosta/nas-k3s.git",
          revision = "manifests",
      )
    }
