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
) : Servarr(name, image, port, database, apiKey, library) {
  /** The variable the apps that call its API take the key from. */
  val apiKeyVariable = "${name.uppercase()}_API_KEY"

  /** Where it keeps the [library], inside the media library. */
  val rootFolder = "$library/library"
  /** The path of the [rootFolder] in its pod, which it reports to other apps. */
  val rootFolderPath = "/data/$rootFolder"
}
