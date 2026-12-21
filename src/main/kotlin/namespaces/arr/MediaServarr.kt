package namespaces.arr

import dsl.sealedsecrets.SealedKey
import dsl.sealedsecrets.SharedSealedEntry
import namespaces.databases.postgres.PostgresUser

/**
 * A Servarr that manages a part of the media [library] and whose API other apps call. Its API key
 * is sealed cluster-wide once: each app that calls the API emits its own copy.
 */
abstract class MediaServarr(
    name: String,
    image: String,
    port: Int,
    database: PostgresUser,
    val library: String,
    apiKey: SealedKey,
) : Servarr(name, image, port, database, library) {
  val apiKey =
      SharedSealedEntry(
          apiKey.key,
          apiKey.ciphertext,
          purpose = "$name-api-key",
          clusterWide = true,
      )
}
