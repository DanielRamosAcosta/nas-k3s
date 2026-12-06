package dsl.pod

import dsl.config.ConfigMapRef
import dsl.config.SealedSecretRef
import imports.k8s.ConfigMapVolumeSource
import imports.k8s.EmptyDirVolumeSource
import imports.k8s.HostPathVolumeSource
import imports.k8s.SecretVolumeSource
import imports.k8s.Volume as K8sVolume

sealed class Volume(internal open val name: String?) {
  internal abstract fun build(name: String): K8sVolume
}

enum class HostPathType(internal val value: String) {
  DIRECTORY("Directory"),
  DIRECTORY_OR_CREATE("DirectoryOrCreate"),
  FILE("File"),
}

class HostPathVolume
internal constructor(private val path: String, name: String?, private val type: HostPathType?) :
    Volume(name) {
  override fun build(name: String): K8sVolume =
      K8sVolume.builder()
          .name(name)
          .hostPath(HostPathVolumeSource.builder().path(path).type(type?.value).build())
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

class EmptyDirVolume internal constructor(name: String?) : Volume(name) {
  override fun build(name: String): K8sVolume =
      K8sVolume.builder().name(name).emptyDir(EmptyDirVolumeSource.builder().build()).build()
}

fun emptyDir(name: String? = null) = EmptyDirVolume(name)

class SecretVolume internal constructor(private val secret: SealedSecretRef) : Volume(secret.name) {
  override fun build(name: String): K8sVolume =
      K8sVolume.builder()
          .name(name)
          .secret(SecretVolumeSource.builder().secretName(secret.name).defaultMode(420).build())
          .build()
}

fun hostPath(path: String, name: String? = null, type: HostPathType? = null) =
    HostPathVolume(path, name, type)

fun ConfigMapRef.asVolume(name: String? = null) = ConfigMapVolume(this, name)
