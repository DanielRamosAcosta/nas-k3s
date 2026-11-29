package media.seerr

import databases.postgres.DatabasePassword
import databases.postgres.POSTGRES_HOST
import databases.postgres.POSTGRES_PORT
import databases.postgres.PostgresUser
import dsl.App
import dsl.Deployment
import dsl.IngressRoute
import dsl.Namespace
import dsl.RootScope
import dsl.ServiceFor
import dsl.http

context(_: RootScope)
fun Seerr(image: String) =
    App("seerr", Namespace.MEDIA) {
      val database = PostgresUser.SEERR
      val seerr = Deployment {
        RunAs(user = 1000, group = 1000)
        Container(image) {
          Port(5055)
          Env {
            ConfigMap(
                "DB_TYPE" to "postgres",
                "DB_HOST" to POSTGRES_HOST,
                "DB_PORT" to POSTGRES_PORT,
                "DB_USER" to database.role,
                "DB_NAME" to database.role,
            )
            DatabasePassword("DB_PASS", database)
            Timezone()
          }
          Mounts { HostPath("/data/seerr", at = "/app/config") }
          Unprivileged()
          ProbesWithStartup(http("/api/v1/settings/public", 5055))
        }
      }
      IngressRoute(ServiceFor(seerr), "seerr.danielramos.me")
    }
