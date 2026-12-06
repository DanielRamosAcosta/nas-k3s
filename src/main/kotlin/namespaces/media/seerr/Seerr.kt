package namespaces.media.seerr

import dsl.App
import dsl.RootScope
import dsl.config.ConfigMap
import dsl.networking.ServiceFor
import dsl.networking.ServiceRef
import dsl.pod.http
import dsl.traefik.IngressRoute
import dsl.workloads.Deployment
import namespaces.databases.DatabasePassword
import namespaces.databases.postgres.PostgresUser
import platform.App
import platform.AppData
import platform.ConfigMap
import platform.IngressRoute
import platform.Namespace
import platform.Port
import platform.ProbesWithStartup
import platform.PublicHost
import platform.Timezone

context(_: RootScope)
fun Seerr(image: String, database: ServiceRef) =
    App("seerr", Namespace.MEDIA) {
      val user = PostgresUser.SEERR
      val seerr = Deployment {
        RunAs(user = 1000, group = 1000)
        Container(image) {
          Port(5055)
          Env {
            ConfigMap(
                "DB_TYPE" to "postgres",
                "DB_HOST" to database.host,
                "DB_PORT" to database.port,
                "DB_USER" to user.role,
                "DB_NAME" to user.role,
            )
            DatabasePassword("DB_PASS", user)
            Timezone()
          }
          Mounts { AppData(at = "/app/config") }
          Unprivileged()
          ProbesWithStartup(http("/api/v1/settings/public"))
        }
      }
      IngressRoute(ServiceFor(seerr), PublicHost("seerr"))
    }
