package dsl.pod

import dsl.K8sDsl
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

  /** The host's [path], to mount. */
  fun HostPath(path: String, type: HostPathType? = null): Volume = hostPath(path, type = type)

  /** The file `<directory>/<fileName>` of [this] ConfigMap. */
  infix fun ConfigMapRef.at(directory: String) {
    container.mounts += MountPoint(asVolume(), "$directory/$fileName", fileName)
  }

  /** A single key as the file `<directory>/<key>`; several keys as files inside [directory]. */
  infix fun SecretRef.at(directory: String) {
    val fileName = keys.singleOrNull()
    container.mounts +=
        if (fileName == null) MountPoint(SecretVolume(this), directory)
        else MountPoint(SecretVolume(this), "$directory/$fileName", fileName)
  }

  infix fun Volume.at(path: String) = Mount(this, at = path)

  /** Mounts [volume] at [at], showing only its [subPath] entry if given. */
  fun Mount(volume: Volume, at: String, readOnly: Boolean = false, subPath: String? = null) {
    container.mounts += MountPoint(volume, at, subPath, readOnly)
  }
}
