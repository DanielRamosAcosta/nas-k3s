package namespaces.arr.radarr

import namespaces.arr.MediaServarr
import versions.Images

object Radarr :
    MediaServarr("radarr", Images.RADARR, port = 7878, library = "movies", RadarrSecret.API_KEY)
