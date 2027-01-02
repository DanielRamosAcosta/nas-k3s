package platform

import dsl.AppScope
import dsl.argocd.Applications
import dsl.networking.NetworkPolicies
import dsl.networking.PodSelector
import dsl.networking.ServiceRef
import dsl.pod.RequireMemoryLimits
import dsl.render
import dsl.sealedsecrets.SealedKey
import dsl.sealedsecrets.SealedSecretRef

/**
 * Other apps are only referenced inside [declare]: reading their members outside it would tie the
 * apps' initialization together.
 */
abstract class NasApp(val name: String, val namespace: Namespace) {
  internal val declaredServices = mutableListOf<ServiceRef>()

  protected fun service(port: Int, purpose: String? = null): ServiceRef =
      ServiceRef(listOfNotNull(name, purpose).joinToString("-"), port, namespace.value)
          .also(declaredServices::add)

  protected fun sealedSecret(
      keys: Collection<SealedKey>,
      purpose: String? = null,
      clusterWide: Boolean = false,
  ) = SealedSecretRef(name, purpose, keys, clusterWide)

  abstract fun AppScope.declare(cluster: Cluster)
}

class Cluster internal constructor(val apps: List<NasApp>) {
  inline fun <reified T> all(): List<T> = apps.filterIsInstance<T>()
}

interface AppOfApps

interface IngressController {
  val ingressPods: PodSelector
  val routedNamespaces: Set<Namespace>
}

interface MetricsCollector {
  val collectorPods: PodSelector
}

fun Nas(vararg apps: NasApp) =
    render(NasPolicies) {
      val cluster = Cluster(apps.toList())
      val scopes = apps.map { app ->
        App(app.name, app.namespace) {
          with(app) { declare(cluster) }
          this
        }
      }
      val routed = cluster.all<IngressController>().single().routedNamespaces.map { it.value }
      val unreachable = scopes.filter { it.routed.isNotEmpty() && it.namespace !in routed }
      check(unreachable.isEmpty()) {
        "Routes in namespaces the ingress controller cannot read: ${unreachable.map { it.name }}"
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
      RequireMemoryLimits()
      K3sNetwork()
      NetworkPolicies(nasNetwork(cluster))
      Applications(
          argocd = apps.single { it is AppOfApps }.name,
          repoUrl = "https://github.com/DanielRamosAcosta/nas-k3s.git",
          revision = "manifests",
      )
    }
