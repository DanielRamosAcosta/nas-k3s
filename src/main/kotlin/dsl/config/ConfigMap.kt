package dsl.config

import dsl.AppScope
import dsl.toDnsLabel
import imports.k8s.KubeConfigMap
import imports.k8s.KubeConfigMapProps
import imports.k8s.ObjectMeta

class ConfigMapRef internal constructor(val name: String, val fileName: String)

context(scope: AppScope)
fun ConfigMap(fileName: String): ConfigMapRef =
    scope.configMaps.getOrPut(fileName) { emitConfigMap(fileName) }

context(scope: AppScope)
private fun emitConfigMap(fileName: String): ConfigMapRef {
  val resource = "${scope.resourceDir}/$fileName"
  val content =
      checkNotNull(Thread.currentThread().contextClassLoader.getResource(resource)) {
            "Resource not found: $resource"
          }
          .readText()
  val ref = ConfigMapRef(toDnsLabel(fileName), fileName)

  KubeConfigMap(
      scope.chart,
      "configmap-${ref.name}",
      KubeConfigMapProps.builder()
          .metadata(ObjectMeta.builder().name(ref.name).build())
          .data(mapOf(fileName to content))
          .build(),
  )
  return ref
}
