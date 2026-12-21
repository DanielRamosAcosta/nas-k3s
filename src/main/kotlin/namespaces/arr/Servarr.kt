package namespaces.arr

import dsl.AppScope
import dsl.networking.Service
import dsl.pod.PodScope
import dsl.pod.http
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.Deployment
import namespaces.databases.postgres.Postgres
import namespaces.databases.postgres.PostgresUser
import platform.AppData
import platform.Cluster
import platform.MediaLibrary
import platform.MediaOwner
import platform.Namespace
import platform.NasApp
import platform.Port
import platform.StandardProbes
import platform.Timezone
import platform.Variables

/**
 * Radarr, Sonarr, Lidarr, Prowlarr…: the *arr apps built on the shared Servarr codebase. [library]
 * is the part of the media library the app manages (`movies`, `tv`…), mounted at `/data/<library>`;
 * none for the ones that never touch the media (Prowlarr). Its data lives in Postgres, as the
 * [database] user: the main database, plus the log one Servarr keeps apart.
 */
abstract class Servarr(
    name: String,
    private val image: String,
    private val port: Int,
    private val database: PostgresUser,
    private val library: String? = null,
) : NasApp(name, Namespace.ARR) {
  val api = service(port)

  /** More of the pod; declared in the app, for the objects it mounts. */
  protected open fun AppScope.extra(): PodScope.() -> Unit = {}

  final override fun AppScope.declare(cluster: Cluster) {
    val extra = extra()
    val logFormatVariable = "${name.uppercase()}__LOG__CONSOLEFORMAT"
    val db = Postgres.login(database)
    val (mainDb, logDb) = db.databases
    val dbPassword = SealedSecret(db.password())
    val postgres = "${name.uppercase()}__POSTGRES"
    val servarr = Deployment {
      // Stopped while its SQLite data moves to Postgres.
      replicas = 0
      extra()
      Container(image) {
        Port(port)
        Env {
          Variables(
              *MediaOwner.hotioEnv,
              logFormatVariable to "Clef",
              "${postgres}__HOST" to db.host,
              "${postgres}__PORT" to db.port,
              "${postgres}__USER" to db.username,
              "${postgres}__MAINDB" to mainDb,
              "${postgres}__LOGDB" to logDb,
          )
          "${postgres}__PASSWORD" from dbPassword
          Timezone()
        }
        Mounts {
          AppData() at "/config"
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
