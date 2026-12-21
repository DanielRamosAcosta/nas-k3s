package namespaces.arr.cleanuparr

import dsl.AppScope
import dsl.networking.Service
import dsl.pod.http
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.Deployment
import namespaces.databases.postgres.Postgres
import namespaces.databases.postgres.PostgresUser
import platform.AppData
import platform.Cluster
import platform.MediaOwner
import platform.Namespace
import platform.NasApp
import platform.Port
import platform.StandardProbes
import platform.Timezone
import platform.Variables
import versions.Images

/**
 * Takes the downloads that never finish out of Deluge and the *arr queues: it strikes the stalled,
 * slow and failed ones and, past the limit, removes them, blocklists the release and searches for
 * another. Its connections to the *arr apps and Deluge, and its rules, live in its Postgres
 * database, set through its UI or API: none of it can be declared here. Reference:
 * https://cleanuparr.github.io/docs
 */
object Cleanuparr : NasApp("cleanuparr", Namespace.ARR) {
  private val api = service(11011)

  override fun AppScope.declare(cluster: Cluster) {
    val db = Postgres.login(PostgresUser.CLEANUPARR)
    val dbPassword = SealedSecret(db.password())
    val cleanuparr = Deployment {
      // Stopped while its SQLite data moves to Postgres.
      replicas = 0
      Container(Images.CLEANUPARR) {
        Port(11011)
        Env {
          Variables(
              *MediaOwner.linuxServerEnv,
              "DATABASE_PROVIDER" to "postgres",
              "POSTGRES_HOST" to db.host,
              "POSTGRES_PORT" to db.port,
              "POSTGRES_USER" to db.username,
              "POSTGRES_DB" to db.name,
          )
          "POSTGRES_PASS" from dbPassword
          Timezone()
        }
        Mounts { AppData() at "/config" }
        StandardProbes(http("/health"))
      }
    }
    Service(api, exposing = cleanuparr)
  }
}
