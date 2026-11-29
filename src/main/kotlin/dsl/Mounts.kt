package dsl

internal class MountPoint(
    val volume: Volume,
    val path: String,
    val subPath: String? = null,
    val readOnly: Boolean = false,
)

@K8sDsl
class MountsScope internal constructor(private val container: ContainerScope) {
  fun HostPath(path: String, at: String, readOnly: Boolean = false) =
      Volume(hostPath(path), at, readOnly)

  /** For a volume shared by several containers of the pod. */
  fun Volume(volume: Volume, at: String, readOnly: Boolean = false) {
    container.mounts += MountPoint(volume, at, readOnly = readOnly)
  }

  /** The single file of [configMap], as `<directory>/<file name>`. */
  fun File(configMap: ConfigMapRef, directory: String) {
    container.mounts +=
        MountPoint(configMap.asVolume(), "$directory/${configMap.fileName}", configMap.fileName)
  }
}
