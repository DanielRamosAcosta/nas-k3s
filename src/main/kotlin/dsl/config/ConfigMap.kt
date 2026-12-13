package dsl.config

import dsl.AppScope
import dsl.toDnsLabel
import org.cdk8s.plus33.k8s.KubeConfigMap
import org.cdk8s.plus33.k8s.KubeConfigMapProps
import org.cdk8s.plus33.k8s.ObjectMeta

class ConfigMapRef internal constructor(val name: String, val fileName: String)

/** ConfigMap holding a single file of the app's resource directory, keyed by its file name. */
context(scope: AppScope)
fun ConfigMap(fileName: String): ConfigMapRef = ConfigMap(fileName) { Resource(fileName) }

/** The content of [fileName] in the app's resource directory. */
context(scope: AppScope)
fun Resource(fileName: String): String {
  val resource = "${scope.resourceDir}/$fileName"
  return checkNotNull(Thread.currentThread().contextClassLoader.getResource(resource)) {
        "Resource not found: $resource"
      }
      .readText()
}

/** ConfigMap holding a single generated file, keyed by its file name. */
context(scope: AppScope)
fun ConfigMap(fileName: String, content: () -> String): ConfigMapRef =
    scope.once("configmap:$fileName") {
      val ref = ConfigMapRef(toDnsLabel(fileName), fileName)
      KubeConfigMap(
          scope.chart,
          "configmap-${ref.name}",
          KubeConfigMapProps.builder()
              .metadata(ObjectMeta.builder().name(ref.name).build())
              .data(mapOf(fileName to content()))
              .build(),
      )
      ref
    }

/**
 * ConfigMap [name] with plain values, typically consumed as environment variables. Several
 * workloads may share it by declaring the very same values.
 */
context(scope: AppScope)
internal fun ValuesConfigMap(name: String, values: Map<String, Any>): List<String> {
  val data = values.mapValues { it.value.toString() }
  val declared =
      scope.once("valuesconfigmap:$name") {
        KubeConfigMap(
            scope.chart,
            "configmap-$name",
            KubeConfigMapProps.builder()
                .metadata(ObjectMeta.builder().name(name).build())
                .data(data)
                .build(),
        )
        data
      }
  check(declared == data) { "ConfigMap '$name' declared twice with different values" }
  return values.keys.sorted()
}
