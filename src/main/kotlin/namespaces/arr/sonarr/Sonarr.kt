package namespaces.arr.sonarr

import namespaces.arr.MediaServarr
import namespaces.databases.postgres.PostgresUser
import versions.Images

object Sonarr :
    MediaServarr(
        "sonarr",
        Images.SONARR,
        port = 8989,
        PostgresUser.SONARR,
        library = "tv",
        SonarrSecret.API_KEY,
    )
