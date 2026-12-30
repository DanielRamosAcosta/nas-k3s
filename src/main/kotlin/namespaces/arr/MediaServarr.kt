package namespaces.arr

import dsl.sealedsecrets.SealedKey
import namespaces.databases.postgres.PostgresUser

/** A Servarr that manages a part of the media [library]. */
abstract class MediaServarr(
    name: String,
    image: String,
    port: Int,
    database: PostgresUser,
    val library: String,
    apiKey: SealedKey,
) : Servarr(name, image, port, database, apiKey, library)
