package namespaces.arr.cleanuparr

import dsl.AppScope
import dsl.networking.Reaches
import dsl.networking.Service
import dsl.pod.Memory
import dsl.pod.Mi
import dsl.pod.http
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.Deployment
import namespaces.arr.deluge.Deluge
import namespaces.arr.lidarr.Lidarr
import namespaces.arr.radarr.Radarr
import namespaces.arr.sonarr.Sonarr
import namespaces.databases.postgres.Postgres
import namespaces.databases.postgres.PostgresUser
import platform.AppData
import platform.Cluster
import platform.Namespace
import platform.NasApp
import platform.Port
import platform.StandardProbes
import platform.Timezone
import platform.Tmp
import platform.Variables
import versions.Images

object Cleanuparr : NasApp("cleanuparr", Namespace.ARR) {
  private val api = service(11011)

  override fun AppScope.declare(cluster: Cluster) {
    val db = Postgres.login(PostgresUser.CLEANUPARR)
    val dbPassword = SealedSecret(db.password())
    val cleanuparr = Deployment {
      // Added through its web: they live in its database.
      Reaches(Radarr.api, Sonarr.api, Lidarr.api, Deluge.api)
      Reaches(db)
      Container(Images.CLEANUPARR) {
        Port(11011)
        Env {
          Variables(
              "DATABASE_PROVIDER" to "postgres",
              "POSTGRES_HOST" to db.host,
              "POSTGRES_PORT" to db.port,
              "POSTGRES_USER" to db.username,
              "POSTGRES_DB" to db.name,
          )
          "POSTGRES_PASS" from dbPassword
          Timezone()
        }
        Mounts {
          AppData() at "/config"
          Tmp()
        }
        Memory(typical = 192.Mi, max = 512.Mi)
        StandardProbes(http("/health"))
      }
    }
    Service(api, exposing = cleanuparr)
  }
}
