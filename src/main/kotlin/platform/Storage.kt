package platform

import dsl.pod.HostPathType
import dsl.pod.MountsScope

private const val MEDIA_LIBRARY = "/cold-data/media"

/** `/data/<app>[/<sub>]`: the app's state, on the fast disk. */
fun MountsScope.AppData(
    sub: String? = null,
    at: String,
    readOnly: Boolean = false,
    type: HostPathType? = null,
) = HostPath(listOfNotNull("/data", appName, sub).joinToString("/"), at, readOnly, type)

/** `/cold-data/<app>[/<sub>]`: the app's bulky files, on the slow disk. */
fun MountsScope.ColdData(
    sub: String? = null,
    at: String,
    readOnly: Boolean = false,
    type: HostPathType? = null,
) = HostPath(listOfNotNull("/cold-data", appName, sub).joinToString("/"), at, readOnly, type)

/** `/cold-data/media[/<sub>]`: the media library shared by several apps. */
fun MountsScope.MediaLibrary(
    sub: String? = null,
    at: String,
    readOnly: Boolean = false,
    type: HostPathType? = null,
) = HostPath(listOfNotNull(MEDIA_LIBRARY, sub).joinToString("/"), at, readOnly, type)
