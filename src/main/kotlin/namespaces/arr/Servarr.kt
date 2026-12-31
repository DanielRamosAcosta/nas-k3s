package namespaces.arr

import dsl.AppScope
import dsl.networking.Service
import dsl.pod.PodScope
import dsl.pod.http
import dsl.sealedsecrets.SealedKey
import dsl.sealedsecrets.SealedSecret
import dsl.sealedsecrets.SharedSealedEntry
import dsl.workloads.Deployment
import namespaces.databases.postgres.Postgres
import namespaces.databases.postgres.PostgresUser
import platform.AppData
import platform.Cluster
import platform.GroupWritableCommand
import platform.MediaLibrary
import platform.Namespace
import platform.NasApp
import platform.Port
import platform.ShareMedia
import platform.StandardProbes
import platform.Timezone
import platform.Tmp
import platform.Variables

/**
 * Radarr, Sonarr, Lidarr, Prowlarr…: the *arr apps built on the shared Servarr codebase. [library]
 * is the part of the media library the app manages (`movies`, `tv`…), mounted at `/data/<library>`;
 * none for the ones that never touch the media (Prowlarr). Its data lives in Postgres, as the
 * [database] user: the main database, plus the log one Servarr keeps apart. What its `config.xml`
 * sets beyond the defaults is declared here: the environment wins over the file. Its API key is
 * sealed cluster-wide once: each app that calls the API emits its own copy. Reference:
 * https://wiki.servarr.com/useful-tools#using-environment-variables-for-config
 */
abstract class Servarr(
    name: String,
    private val image: String,
    private val port: Int,
    private val database: PostgresUser,
    apiKey: SealedKey,
    private val library: String? = null,
) : NasApp(name, Namespace.ARR) {
  val api = service(port)
  val apiKey =
      SharedSealedEntry(
          apiKey.key,
          apiKey.ciphertext,
          purpose = "$name-api-key",
          clusterWide = true,
      )

  /** Every name the Service answers to inside the cluster. */
  private val allowedHosts =
      with(api) { listOf(name, "$name.$namespace", "$name.$namespace.svc", host).joinToString(",") }

  /** More of the pod; declared in the app, for the objects it mounts. */
  protected open fun AppScope.extra(): PodScope.() -> Unit = {}

  final override fun AppScope.declare(cluster: Cluster) {
    val extra = extra()
    val prefix = name.uppercase()
    val ownApiKey = SealedSecret(apiKey, purpose = "api-key")
    val db = Postgres.login(database)
    val (mainDb, logDb) = db.databases
    val dbPassword = SealedSecret(db.password())
    val postgres = "${prefix}__POSTGRES"
    val servarr = Deployment {
      extra()
      if (library != null) ShareMedia()
      Container(image) {
        Port(port)
        GroupWritableCommand(
            "/app/bin/${name.replaceFirstChar(Char::uppercase)} --nobrowser --data=/config"
        )
        Env {
          Variables(
              "${prefix}__LOG__CONSOLEFORMAT" to "Clef",
              "${prefix}__AUTH__METHOD" to "Forms",
              "${prefix}__AUTH__REQUIRED" to "DisabledForLocalAddresses",
              "${prefix}__SERVER__ALLOWEDHOSTS" to allowedHosts,
              "${postgres}__HOST" to db.host,
              "${postgres}__PORT" to db.port,
              "${postgres}__USER" to db.username,
              "${postgres}__MAINDB" to mainDb,
              "${postgres}__LOGDB" to logDb,
          )
          "${prefix}__AUTH__APIKEY" from ownApiKey
          "${postgres}__PASSWORD" from dbPassword
          Timezone()
        }
        Mounts {
          AppData() at "/config"
          Tmp()
          // Deluge mounts its downloads at the very same path, so imports are hardlinks.
          if (library != null) MediaLibrary(library) at "/data/$library"
        }
        // Allowed Hosts rejects the kubelet's probes, which arrive with the pod IP as Host.
        StandardProbes(http("/ping", host = "localhost"))
      }
    }
    Service(api, exposing = servarr)
  }
}
