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
 * Under `/cold-data` the directory must already exist, so that a typo never creates an empty
 * library.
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

fun MountsScope.AppData(sub: String? = null) =
    NasDirectory(listOfNotNull(APP_STATE, appName, sub).joinToString("/"))

fun MountsScope.AppData(app: NasApp, sub: String) =
    NasDirectory("$APP_STATE/${app.name}/$sub", name = app.name)

fun MountsScope.ColdData(sub: String? = null) =
    NasDirectory(listOfNotNull(COLD_DATA, appName, sub).joinToString("/"))

fun MountsScope.MediaLibrary(sub: String? = null, name: String? = null) =
    NasDirectory(listOfNotNull(MEDIA_LIBRARY, sub).joinToString("/"), name)

fun MountsScope.SharedFolder(folder: String, sub: String? = null) =
    NasDirectory(listOfNotNull(COLD_DATA, folder, sub).joinToString("/"))

private val tmp = emptyDir("tmp")

fun MountsScope.Tmp() = tmp at "/tmp"

fun MountsScope.NginxScratch() {
  emptyDir("nginx-run") at "/run"
  emptyDir("nginx-cache") at "/var/cache/nginx"
}
