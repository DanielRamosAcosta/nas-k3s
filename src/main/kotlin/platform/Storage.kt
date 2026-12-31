package platform

import dsl.pod.HostPathType
import dsl.pod.MountsScope
import dsl.pod.Volume
import dsl.pod.emptyDir
import dsl.pod.hostPath

private const val APP_STATE = "/data"
private const val COLD_DATA = "/cold-data"
private const val MEDIA_LIBRARY = "$COLD_DATA/media"

/**
 * A directory of the NAS disks. Under `/data` it is state the app owns, created on the first
 * deploy; under `/cold-data` it must already exist, so that a typo never creates an empty library.
 */
private fun NasDirectory(path: String, name: String? = null): Volume =
    hostPath(
        path,
        name,
        type =
            when {
              path.startsWith("$APP_STATE/") -> HostPathType.DIRECTORY_OR_CREATE
              path.startsWith("$COLD_DATA/") -> HostPathType.DIRECTORY
              else -> error("'$path' is not on a NAS disk")
            },
    )

/** `/data/<app>[/<sub>]`: the app's state, on the fast disk. */
fun MountsScope.AppData(sub: String? = null) =
    NasDirectory(listOfNotNull(APP_STATE, appName, sub).joinToString("/"))

/** `/data/<app>/<sub>` of another [app], in a volume named after it. */
fun MountsScope.AppData(app: NasApp, sub: String) =
    NasDirectory("$APP_STATE/${app.name}/$sub", name = app.name)

/** `/cold-data/<app>[/<sub>]`: the app's bulky files, on the slow disk. */
fun MountsScope.ColdData(sub: String? = null) =
    NasDirectory(listOfNotNull(COLD_DATA, appName, sub).joinToString("/"))

/**
 * `/cold-data/media[/<sub>]`: the media library shared by several apps. [name] the volume when two
 * of them end in the same directory.
 */
fun MountsScope.MediaLibrary(sub: String? = null, name: String? = null) =
    NasDirectory(listOfNotNull(MEDIA_LIBRARY, sub).joinToString("/"), name)

/**
 * `/cold-data/<folder>[/<sub>]`: a folder of the user's own, like `downloads`, that apps also write
 * to. It is named after what it holds, not after any app.
 */
fun MountsScope.SharedFolder(folder: String, sub: String? = null) =
    NasDirectory(listOfNotNull(COLD_DATA, folder, sub).joinToString("/"))

private val tmp = emptyDir("tmp")

/** A scratch `/tmp`, shared by the pod: the read-only root filesystem takes the image's away. */
fun MountsScope.Tmp() = tmp at "/tmp"

/** What nginx writes besides its logs: its pid and its temporary files. */
fun MountsScope.NginxScratch() {
  emptyDir("nginx-run") at "/run"
  emptyDir("nginx-cache") at "/var/cache/nginx"
}
