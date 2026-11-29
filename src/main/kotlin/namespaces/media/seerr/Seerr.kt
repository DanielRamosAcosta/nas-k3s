package namespaces.media.seerr

import dsl.App
import dsl.Namespace
import dsl.RootScope
import dsl.networking.IngressRoute
import dsl.networking.ServiceFor
import dsl.pod.http
import dsl.workloads.Deployment
import namespaces.databases.DatabasePassword
import namespaces.databases.postgres.POSTGRES_HOST
import namespaces.databases.postgres.POSTGRES_PORT
import namespaces.databases.postgres.PostgresUser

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
          ProbesWithStartup(http("/api/v1/settings/public"))
        }
      }
      IngressRoute(ServiceFor(seerr), "seerr.danielramos.me")
    }
