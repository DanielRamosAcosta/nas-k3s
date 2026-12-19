package namespaces.arr.lidarr

import namespaces.arr.Servarr
import versions.Images

object Lidarr : Servarr("lidarr", Images.LIDARR, port = 8686, library = "music")
