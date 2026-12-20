package namespaces.arr.sonarr

import namespaces.arr.MediaServarr
import versions.Images

object Sonarr :
    MediaServarr("sonarr", Images.SONARR, port = 8989, library = "tv", SonarrSecret.API_KEY)
