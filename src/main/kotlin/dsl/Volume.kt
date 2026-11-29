package dsl

import imports.k8s.ConfigMapVolumeSource
import imports.k8s.HostPathVolumeSource
import imports.k8s.Volume as K8sVolume

sealed class Volume(internal open val name: String?) {
  internal abstract fun build(name: String): K8sVolume
}

class HostPathVolume internal constructor(private val path: String, name: String?) : Volume(name) {
  override fun build(name: String): K8sVolume =
      K8sVolume.builder()
          .name(name)
          .hostPath(HostPathVolumeSource.builder().path(path).build())
          .build()
}

class ConfigMapVolume internal constructor(private val configMap: ConfigMapRef, name: String?) :
    Volume(name ?: configMap.name) {
  override fun build(name: String): K8sVolume =
      K8sVolume.builder()
          .name(name)
          .configMap(ConfigMapVolumeSource.builder().name(configMap.name).build())
          .build()
}

fun hostPath(path: String, name: String? = null) = HostPathVolume(path, name)

fun ConfigMapRef.asVolume(name: String? = null) = ConfigMapVolume(this, name)
