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

  fun HostPath(path: String, type: HostPathType? = null): Volume = hostPath(path, type = type)

  infix fun ConfigMapRef.at(directory: String) {
    container.mounts += MountPoint(asVolume(), "$directory/$fileName", fileName)
  }

  infix fun SecretRef.at(directory: String) {
    val fileName = keys.singleOrNull()
    container.mounts +=
        if (fileName == null) MountPoint(SecretVolume(this), directory)
        else MountPoint(SecretVolume(this), "$directory/$fileName", fileName)
  }

  infix fun Volume.at(path: String) = Mount(this, at = path)

  fun Mount(volume: Volume, at: String, readOnly: Boolean = false, subPath: String? = null) {
    container.mounts += MountPoint(volume, at, subPath, readOnly)
  }
}
