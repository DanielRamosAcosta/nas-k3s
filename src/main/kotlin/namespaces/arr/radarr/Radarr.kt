package namespaces.arr.radarr

import namespaces.arr.MediaServarr
import namespaces.databases.postgres.PostgresUser
import versions.Images

object Radarr :
    MediaServarr(
        "radarr",
        Images.RADARR,
        port = 7878,
        PostgresUser.RADARR,
        library = "movies",
        RadarrSecret.API_KEY,
    )
