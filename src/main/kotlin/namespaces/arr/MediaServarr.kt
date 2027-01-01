package namespaces.arr

import dsl.sealedsecrets.SealedKey
import namespaces.databases.postgres.PostgresUser

abstract class MediaServarr(
    name: String,
    image: String,
    port: Int,
    database: PostgresUser,
    val library: String,
    apiKey: SealedKey,
) : Servarr(name, image, port, database, apiKey, library) {
  val apiKeyVariable = "${name.uppercase()}_API_KEY"

  val rootFolder = "$library/library"
  val rootFolderPath = "/data/$rootFolder"
}
