package dsl.pod

import dsl.K8sDsl
import dsl.config.ConfigMap
import dsl.config.ConfigMapRef
import dsl.config.SecretRef

internal class MountPoint(
    val volume: Volume,
    val path: String,
    val subPath: String? = null,
    val readOnly: Boolean = false,
)

@K8sDsl
class MountsScope internal constructor(internal val container: ContainerScope) {
  internal val appName
    get() = container.app.name

  fun HostPath(
      path: String,
      at: String,
      readOnly: Boolean = false,
      type: HostPathType? = null,
  ) = Volume(hostPath(path, type = type), at, readOnly)

  /** For a volume shared by several containers of the pod. */
  fun Volume(volume: Volume, at: String, readOnly: Boolean = false) {
    container.mounts += MountPoint(volume, at, readOnly = readOnly)
  }

  /** A file of the app's resource directory, through its own ConfigMap. */
  fun File(fileName: String, directory: String) {
    val configMap = with(container.app) { ConfigMap(fileName) }
    File(configMap, directory)
  }

  /** A generated file (e.g. a serialized configuration object), through its own ConfigMap. */
  fun File(fileName: String, directory: String, content: String) {
    val configMap = with(container.app) { ConfigMap(fileName) { content } }
    File(configMap, directory)
  }

  fun File(configMap: ConfigMapRef, directory: String) {
    container.mounts +=
        MountPoint(configMap.asVolume(), "$directory/${configMap.fileName}", configMap.fileName)
  }

  /** Every key of [secret], as a file inside [directory]. */
  fun Files(secret: SecretRef, directory: String) {
    container.mounts += MountPoint(SecretVolume(secret), directory)
  }

  /** The single key of [secret], as a file inside [directory]. */
  fun File(secret: SecretRef, directory: String) {
    val fileName = secret.keys.single()
    container.mounts += MountPoint(SecretVolume(secret), "$directory/$fileName", fileName)
  }

  /** Mounts [volume] at [at] showing only its [subPath] entry. */
  fun SubPath(volume: Volume, subPath: String, at: String, readOnly: Boolean = false) {
    container.mounts += MountPoint(volume, at, subPath, readOnly)
  }
}
