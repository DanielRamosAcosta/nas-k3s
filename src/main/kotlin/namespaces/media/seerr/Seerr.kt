package namespaces.media.seerr

import dsl.App
import dsl.Namespace
import dsl.RootScope
import dsl.networking.IngressRoute
import dsl.networking.PublicHost
import dsl.networking.ServiceFor
import dsl.networking.ServiceRef
import dsl.pod.http
import dsl.workloads.Deployment
import namespaces.databases.DatabasePassword
import namespaces.databases.postgres.PostgresUser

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
