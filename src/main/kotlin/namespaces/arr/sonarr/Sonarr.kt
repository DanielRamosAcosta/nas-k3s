package namespaces.arr.sonarr

import namespaces.arr.Servarr
import versions.Images

object Sonarr : Servarr("sonarr", Images.SONARR, port = 8989, library = "tv")
