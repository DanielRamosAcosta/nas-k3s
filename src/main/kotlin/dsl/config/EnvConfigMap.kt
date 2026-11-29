package dsl.config

import dsl.AppScope
import imports.k8s.KubeConfigMap
import imports.k8s.KubeConfigMapProps
import imports.k8s.ObjectMeta

internal class EnvConfigMapRef(val name: String, val keys: List<String>)

context(scope: AppScope)
internal fun envConfigMap(name: String, values: Map<String, Any>): EnvConfigMapRef {
  KubeConfigMap(
      scope.chart,
      "configmap-$name",
      KubeConfigMapProps.builder()
          .metadata(ObjectMeta.builder().name(name).build())
          .data(values.mapValues { it.value.toString() })
          .build(),
  )
  return EnvConfigMapRef(name, values.keys.sorted())
}
