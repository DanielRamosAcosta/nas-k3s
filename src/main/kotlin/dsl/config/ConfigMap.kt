package dsl.config

import dsl.AppScope
import dsl.toDnsLabel
import imports.k8s.KubeConfigMap
import imports.k8s.KubeConfigMapProps
import imports.k8s.ObjectMeta

class ConfigMapRef internal constructor(val name: String, val fileName: String)

/** ConfigMap holding a single file of the app's resource directory, keyed by its file name. */
context(scope: AppScope)
fun ConfigMap(fileName: String): ConfigMapRef = ConfigMap(fileName) { resource(fileName) }

context(scope: AppScope)
private fun resource(fileName: String): String {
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

/** ConfigMap [name] with plain values, typically consumed as environment variables. */
context(scope: AppScope)
internal fun ValuesConfigMap(name: String, values: Map<String, Any>): List<String> {
  KubeConfigMap(
      scope.chart,
      "configmap-$name",
      KubeConfigMapProps.builder()
          .metadata(ObjectMeta.builder().name(name).build())
          .data(values.mapValues { it.value.toString() })
          .build(),
  )
  return values.keys.sorted()
}
