package namespaces.arr

import dsl.pod.Gi
import dsl.sealedsecrets.SealedKey
import io.fabric8.kubernetes.api.model.Quantity
import namespaces.databases.postgres.PostgresUser

abstract class MediaServarr(
    name: String,
    image: String,
    port: Int,
    database: PostgresUser,
    val library: String,
    apiKey: SealedKey,
    maxMemory: Quantity = 1.Gi,
) : Servarr(name, image, port, database, apiKey, library, maxMemory) {
  val apiKeyVariable = "${name.uppercase()}_API_KEY"

  val rootFolder = "$library/library"
  val rootFolderPath = "/data/$rootFolder"
}
