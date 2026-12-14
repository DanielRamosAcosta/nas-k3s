package dsl.config

import dsl.AppScope
import dsl.objectMeta
import dsl.toDnsLabel
import io.fabric8.kubernetes.api.model.ConfigMapBuilder

class ConfigMapRef internal constructor(val name: String, val fileName: String)

/** ConfigMap holding a single file of the app's resource directory, keyed by its file name. */
context(scope: AppScope)
fun ConfigMap(fileName: String): ConfigMapRef = ConfigMap(fileName, Resource(fileName))

/** The content of [fileName] in the app's resource directory. */
context(scope: AppScope)
fun Resource(fileName: String): String {
  val resource = "${scope.resourceDir}/$fileName"
  return checkNotNull(Thread.currentThread().contextClassLoader.getResource(resource)) {
        "Resource not found: $resource"
      }
      .readText()
}

/** ConfigMap `<app>-<file>` holding a single generated file, keyed by its file name. */
context(scope: AppScope)
fun ConfigMap(fileName: String, content: String): ConfigMapRef =
    scope.once("configmap:$fileName") {
      val ref = ConfigMapRef("${scope.name}-${toDnsLabel(fileName)}", fileName)
      scope.add(
          ConfigMapBuilder()
              .withMetadata(objectMeta(ref.name))
              .addToData(mapOf(fileName to content))
              .build()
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
        scope.add(ConfigMapBuilder().withMetadata(objectMeta(name)).addToData(data).build())
        data
      }
  check(declared == data) { "ConfigMap '$name' declared twice with different values" }
  return values.keys.sorted()
}
