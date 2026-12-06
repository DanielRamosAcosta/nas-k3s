package dsl.pod

import dsl.K8sDsl
import dsl.config.ConfigMap
import dsl.config.ConfigMapRef
import dsl.config.SealedSecretRef

private const val MEDIA_LIBRARY = "/cold-data/media"

internal class MountPoint(
    val volume: Volume,
    val path: String,
    val subPath: String? = null,
    val readOnly: Boolean = false,
)

@K8sDsl
class MountsScope internal constructor(private val container: ContainerScope) {
  /** `/data/<app>[/<sub>]`: the app's state, on the fast disk. */
  fun AppData(
      sub: String? = null,
      at: String,
      readOnly: Boolean = false,
      type: HostPathType? = null,
  ) = HostPath(appPath("/data", sub), at, readOnly, type)

  /** `/cold-data/<app>[/<sub>]`: the app's bulky files, on the slow disk. */
  fun ColdData(
      sub: String? = null,
      at: String,
      readOnly: Boolean = false,
      type: HostPathType? = null,
  ) = HostPath(appPath("/cold-data", sub), at, readOnly, type)

  /** `/cold-data/media[/<sub>]`: the media library shared by several apps. */
  fun MediaLibrary(
      sub: String? = null,
      at: String,
      readOnly: Boolean = false,
      type: HostPathType? = null,
  ) = HostPath(listOfNotNull(MEDIA_LIBRARY, sub).joinToString("/"), at, readOnly, type)

  private fun appPath(disk: String, sub: String?) =
      listOfNotNull(disk, container.app.name, sub).joinToString("/")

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

  /**
   * [template] from the app's resources with `${VAR}` placeholders filled from [env], mounted
   * read-only as the file [at]. An init container renders it, so the secrets never land in a
   * ConfigMap.
   */
  fun Template(template: String, at: String, env: EnvScope.() -> Unit = {}) {
    val configMap = with(container.app) { ConfigMap(template) }
    val rendered = container.pod.render(configMap, env)
    container.mounts += MountPoint(rendered, at, subPath = template, readOnly = true)
  }

  fun File(secret: SealedSecretRef, directory: String) {
    val fileName = secret.keys.single()
    container.mounts += MountPoint(SecretVolume(secret), "$directory/$fileName", fileName)
  }

  fun File(configMap: ConfigMapRef, directory: String) {
    container.mounts +=
        MountPoint(configMap.asVolume(), "$directory/${configMap.fileName}", configMap.fileName)
  }
}
