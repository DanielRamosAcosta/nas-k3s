package namespaces.arr.lidarr

import namespaces.arr.MediaServarr
import versions.Images

object Lidarr :
    MediaServarr("lidarr", Images.LIDARR, port = 8686, library = "music", LidarrSecret.API_KEY)
