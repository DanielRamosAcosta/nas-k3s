package dsl

import io.fabric8.kubernetes.api.model.HasMetadata
import java.io.File

@K8sDsl
class RootScope internal constructor(internal val policies: List<WorkloadPolicy>) {
  internal val apps = mutableListOf<AppScope>()
}

@K8sDsl
class AppScope
internal constructor(
    internal val root: RootScope,
    internal val name: String,
    internal val namespace: String,
    internal val labels: Map<String, String>,
) {
  /** Classpath directory with the app's files: `<namespace>/<app>`. */
  internal val resourceDir = "$namespace/$name"

  internal val objects = mutableListOf<HasMetadata>()

  private val declared = mutableMapOf<Any, Any>()

  /** Objects declared once per app even when several pieces ask for them. */
  @Suppress("UNCHECKED_CAST")
  internal fun <T : Any> once(key: Any, declare: () -> T): T = declared.getOrPut(key, declare) as T

  internal fun add(obj: HasMetadata) {
    check(objects.none { it.kind == obj.kind && it.metadata.name == obj.metadata.name }) {
      "App '$name' declares ${obj.kind} '${obj.metadata.name}' twice"
    }
    objects += obj
  }
}

/**
 * Writes every [App] declared in [content] into `dist/<app>/`, one `<Kind>-<name>.yaml` per object,
 * applying [policies] to all their workloads.
 */
fun render(policies: List<WorkloadPolicy> = emptyList(), content: RootScope.() -> Unit) {
  val root = RootScope(policies).apply(content)
  val dist = File("dist")
  dist.deleteRecursively()
  root.apps.forEach { app ->
    app.objects.forEach { obj ->
      app.place(obj)
      val file = dist.resolve("${app.name}/${obj.kind}-${obj.metadata.name}.yaml")
      file.parentFile.mkdirs()
      file.writeText(toManifest(obj))
    }
  }
}

/** An app: its own namespace, and [labels] on every object it contains. */
context(root: RootScope)
fun <T> App(
    name: String,
    namespace: String,
    labels: Map<String, String> = emptyMap(),
    content: AppScope.() -> T,
): T {
  check(root.apps.none { it.name == name }) { "App '$name' declared twice" }
  val app = AppScope(root, name, namespace, labels)
  root.apps += app
  return app.content()
}

/** Kinds that live outside any namespace, which the app's namespace must not reach. */
private val clusterScopedKinds =
    setOf(
        "APIService",
        "ClusterRole",
        "ClusterRoleBinding",
        "CustomResourceDefinition",
        "IngressClass",
        "MutatingWebhookConfiguration",
        "Namespace",
        "PersistentVolume",
        "PriorityClass",
        "StorageClass",
        "ValidatingWebhookConfiguration",
    )

/**
 * The app's namespace, unless the object is cluster-wide or names its own; the app's labels, over
 * the object's own (a chart's `app` label included), so that every object belongs to the app.
 */
private fun AppScope.place(obj: HasMetadata) {
  val metadata = obj.metadata
  metadata.namespace = if (obj.kind in clusterScopedKinds) null else metadata.namespace ?: namespace
  metadata.labels = metadata.labels.orEmpty() + labels
}
