package dsl.pod

import dsl.config.ConfigMapRef
import dsl.config.SecretRef
import org.cdk8s.plus33.k8s.ConfigMapVolumeSource
import org.cdk8s.plus33.k8s.EmptyDirVolumeSource
import org.cdk8s.plus33.k8s.HostPathVolumeSource
import org.cdk8s.plus33.k8s.SecretVolumeSource
import org.cdk8s.plus33.k8s.Volume as K8sVolume

sealed class Volume(internal open val name: String?) {
  internal abstract fun build(name: String): K8sVolume
}

enum class HostPathType(internal val value: String) {
  DIRECTORY("Directory"),
  DIRECTORY_OR_CREATE("DirectoryOrCreate"),
  FILE("File"),
}

/** Mounts of the same host path, in any container of the pod, share one volume. */
class HostPathVolume
internal constructor(private val path: String, name: String?, private val type: HostPathType?) :
    Volume(name) {
  override fun build(name: String): K8sVolume =
      K8sVolume.builder()
          .name(name)
          .hostPath(HostPathVolumeSource.builder().path(path).type(type?.value).build())
          .build()

  override fun equals(other: Any?) =
      other is HostPathVolume && path == other.path && name == other.name && type == other.type

  override fun hashCode() = path.hashCode()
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

class SecretVolume internal constructor(private val secret: SecretRef) : Volume(secret.name) {
  override fun build(name: String): K8sVolume =
      K8sVolume.builder()
          .name(name)
          .secret(SecretVolumeSource.builder().secretName(secret.name).build())
          .build()

  override fun equals(other: Any?) = other is SecretVolume && secret.name == other.secret.name

  override fun hashCode() = secret.name.hashCode()
}

fun hostPath(path: String, name: String? = null, type: HostPathType? = null) =
    HostPathVolume(path, name, type)

fun emptyDir(name: String? = null) = EmptyDirVolume(name)

fun ConfigMapRef.asVolume(name: String? = null) = ConfigMapVolume(this, name)
