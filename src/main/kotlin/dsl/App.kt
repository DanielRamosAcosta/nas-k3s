package dsl

import dsl.networking.NetworkedPod
import dsl.networking.ServiceRef
import io.fabric8.kubernetes.api.model.HasMetadata
import io.fabric8.kubernetes.api.model.Service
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
  internal val resourceDir = "$namespace/$name"

  internal val objects = mutableListOf<HasMetadata>()

  internal val pods = mutableListOf<NetworkedPod>()
  internal val routed = mutableListOf<ServiceRef>()
  internal val chartServices = mutableListOf<Service>()

  private val declared = mutableMapOf<Any, Any>()

  @Suppress("UNCHECKED_CAST")
  internal fun <T : Any> once(key: Any, declare: () -> T): T = declared.getOrPut(key, declare) as T

  internal fun add(obj: HasMetadata) {
    check(objects.none { it.isNamedLike(obj) && namespaceOf(it) == namespaceOf(obj) }) {
      "App '$name' declares ${obj.kind} '${obj.metadata.name}' twice"
    }
    objects += obj
  }

  internal fun namespaceOf(obj: HasMetadata) = obj.metadata.namespace ?: namespace

  internal fun fileName(obj: HasMetadata): String {
    val repeated = objects.count { it.isNamedLike(obj) } > 1
    return listOfNotNull(obj.kind, namespaceOf(obj).takeIf { repeated }, obj.metadata.name)
        .joinToString("-", postfix = ".yaml")
  }
}

fun render(policies: List<WorkloadPolicy> = emptyList(), content: RootScope.() -> Unit) {
  val root = RootScope(policies).apply(content)
  val dist = File("dist")
  dist.deleteRecursively()
  root.apps.forEach { app ->
    app.objects.forEach { obj ->
      app.place(obj)
      val file = dist.resolve("${app.name}/${app.fileName(obj)}")
      file.parentFile.mkdirs()
      file.writeText(toManifest(obj))
    }
  }
}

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

private fun HasMetadata.isNamedLike(other: HasMetadata) =
    kind == other.kind && metadata.name == other.metadata.name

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

private fun AppScope.place(obj: HasMetadata) {
  val metadata = obj.metadata
  metadata.namespace = if (obj.kind in clusterScopedKinds) null else metadata.namespace ?: namespace
  metadata.labels = metadata.labels.orEmpty() + labels
}
