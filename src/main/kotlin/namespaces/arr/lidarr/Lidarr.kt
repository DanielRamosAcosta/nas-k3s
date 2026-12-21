package namespaces.arr.lidarr

import namespaces.arr.MediaServarr
import namespaces.databases.postgres.PostgresUser
import versions.Images

object Lidarr :
    MediaServarr(
        "lidarr",
        Images.LIDARR,
        port = 8686,
        PostgresUser.LIDARR,
        library = "music",
        LidarrSecret.API_KEY,
    )
