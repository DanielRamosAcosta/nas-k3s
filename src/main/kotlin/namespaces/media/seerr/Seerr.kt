package namespaces.media.seerr

import dsl.App
import dsl.RootScope
import dsl.config.ConfigMap
import dsl.networking.Service
import dsl.pod.http
import dsl.traefik.IngressRoute
import dsl.workloads.Deployment
import namespaces.databases.DatabasePassword
import namespaces.databases.DatabaseServer
import namespaces.databases.postgres.PostgresUser
import platform.App
import platform.AppData
import platform.ConfigMap
import platform.Namespace
import platform.Port
import platform.ProbesWithStartup
import platform.PublicHost
import platform.Timezone
import platform.publishing

context(_: RootScope)
fun Seerr(image: String, database: DatabaseServer<PostgresUser>) =
    App("seerr", Namespace.MEDIA) {
      val db = database.login(PostgresUser.SEERR)
      val seerr = Deployment {
        RunAs(user = 1000, group = 1000)
        Container(image) {
          Port(5055)
          Env {
            ConfigMap(
                "DB_TYPE" to "postgres",
                "DB_HOST" to db.host,
                "DB_PORT" to db.port,
                "DB_USER" to db.username,
                "DB_NAME" to db.name,
            )
            DatabasePassword("DB_PASS", db)
            Timezone()
          }
          Mounts { AppData(at = "/app/config") }
          Unprivileged()
          ProbesWithStartup(http("/api/v1/settings/public"))
        }
      }
      IngressRoute.publishing(Service.exposing(seerr), at = PublicHost("seerr"))
    }
