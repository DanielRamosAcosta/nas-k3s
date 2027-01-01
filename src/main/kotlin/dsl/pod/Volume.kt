package dsl.pod

import dsl.config.ConfigMapRef
import dsl.config.SecretRef
import dsl.toDnsLabel
import io.fabric8.kubernetes.api.model.ConfigMapVolumeSourceBuilder
import io.fabric8.kubernetes.api.model.EmptyDirVolumeSource
import io.fabric8.kubernetes.api.model.HostPathVolumeSourceBuilder
import io.fabric8.kubernetes.api.model.SecretVolumeSourceBuilder
import io.fabric8.kubernetes.api.model.Volume as K8sVolume
import io.fabric8.kubernetes.api.model.VolumeBuilder

sealed class Volume(internal open val name: String?) {
  internal abstract fun build(name: String): K8sVolume
}

enum class HostPathType(internal val value: String) {
  DIRECTORY("Directory"),
  DIRECTORY_OR_CREATE("DirectoryOrCreate"),
  FILE("File"),
  CHAR_DEVICE("CharDevice"),
}

class HostPathVolume
internal constructor(private val path: String, name: String?, private val type: HostPathType?) :
    Volume(name) {
  override fun build(name: String): K8sVolume =
      VolumeBuilder()
          .withName(name)
          .withHostPath(HostPathVolumeSourceBuilder().withPath(path).withType(type?.value).build())
          .build()

  override fun equals(other: Any?) =
      other is HostPathVolume && path == other.path && name == other.name && type == other.type

  override fun hashCode() = path.hashCode()
}

class ConfigMapVolume internal constructor(private val configMap: ConfigMapRef, name: String?) :
    Volume(name ?: configMap.name) {
  override fun build(name: String): K8sVolume =
      VolumeBuilder()
          .withName(name)
          .withConfigMap(ConfigMapVolumeSourceBuilder().withName(configMap.name).build())
          .build()
}

class EmptyDirVolume internal constructor(name: String?) : Volume(name) {
  override fun build(name: String): K8sVolume =
      VolumeBuilder().withName(name).withEmptyDir(EmptyDirVolumeSource()).build()
}

class SecretVolume internal constructor(private val secret: SecretRef) : Volume(secret.name) {
  override fun build(name: String): K8sVolume =
      VolumeBuilder()
          .withName(name)
          .withSecret(SecretVolumeSourceBuilder().withSecretName(secret.name).build())
          .build()

  override fun equals(other: Any?) = other is SecretVolume && secret.name == other.secret.name

  override fun hashCode() = secret.name.hashCode()
}

fun hostPath(path: String, name: String? = null, type: HostPathType? = null) =
    HostPathVolume(path, name, type)

fun emptyDir(name: String? = null) = EmptyDirVolume(name)

fun ConfigMapRef.asVolume(name: String? = null) = ConfigMapVolume(this, name)

internal fun volumeNames(containers: List<ContainerScope>): Map<Volume, String> {
  val names = linkedMapOf<Volume, String>()
  containers
      .flatMap { it.mounts }
      .forEach { mount ->
        names.getOrPut(mount.volume) { mount.volume.name ?: nameAfterMountPath(mount.path) }
      }
  names.values
      .groupingBy { it }
      .eachCount()
      .filterValues { it > 1 }
      .keys
      .forEach { error("Several volumes resolve to the name '$it': name them explicitly") }
  return names
}

private fun nameAfterMountPath(path: String) = toDnsLabel(path.trimEnd('/').substringAfterLast('/'))
