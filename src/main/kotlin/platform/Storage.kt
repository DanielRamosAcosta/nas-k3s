package platform

import dsl.pod.HostPathType
import dsl.pod.MountsScope
import dsl.pod.Volume
import dsl.pod.hostPath

private const val APP_STATE = "/data"
private const val COLD_DATA = "/cold-data"
private const val MEDIA_LIBRARY = "$COLD_DATA/media"

/**
 * A directory of the NAS disks. Under `/data` it is state the app owns, created on the first
 * deploy; under `/cold-data` it must already exist, so that a typo never creates an empty library.
 *
 * Apps mount [AppData], [ColdData] and [MediaLibrary]; the callers left here sit outside that
 * layout. Moving them means moving btrfs subvolumes and their snapper snapshots by hand on the NAS,
 * so they keep their TODOs until someone is physically there.
 */
fun NasDirectory(path: String, name: String? = null): Volume =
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

/** `/cold-data/<app>[/<sub>]`: the app's bulky files, on the slow disk. */
fun MountsScope.ColdData(sub: String? = null) =
    NasDirectory(listOfNotNull(COLD_DATA, appName, sub).joinToString("/"))

/**
 * `/cold-data/media[/<sub>]`: the media library shared by several apps. [name] the volume when two
 * of them end in the same directory.
 */
fun MountsScope.MediaLibrary(sub: String? = null, name: String? = null) =
    NasDirectory(listOfNotNull(MEDIA_LIBRARY, sub).joinToString("/"), name)
