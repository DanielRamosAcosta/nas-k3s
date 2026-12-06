package namespaces.media.grimmory

import dsl.App
import dsl.RootScope
import dsl.config.ConfigMap
import dsl.networking.ServiceFor
import dsl.networking.ServiceRef
import dsl.pod.http
import dsl.traefik.IngressRoute
import dsl.workloads.Deployment
import kotlin.time.Duration.Companion.minutes
import namespaces.databases.DatabasePassword
import namespaces.databases.mariadb.MariaDbUser
import platform.App
import platform.ColdData
import platform.ConfigMap
import platform.IngressRoute
import platform.Namespace
import platform.Port
import platform.ProbesWithStartup
import platform.PublicHost
import platform.Timezone

context(_: RootScope)
fun Grimmory(image: String, database: ServiceRef) =
    App("grimmory", Namespace.MEDIA) {
      val user = MariaDbUser.GRIMMORY
      val grimmory = Deployment {
        Container(image) {
          Port(6060)
          Env {
            ConfigMap(
                "USER_ID" to 0,
                "GROUP_ID" to 0,
                "DATABASE_URL" to "jdbc:mariadb://${database.host}:${database.port}/${user.role}",
                "DATABASE_USERNAME" to user.role,
                "LOGGING_CONFIG" to "/config/logback-spring.xml",
            )
            DatabasePassword("DATABASE_PASSWORD", user)
            Timezone()
          }
          Mounts {
            ColdData("data", at = "/app/data")
            ColdData("books", at = "/books")
            ColdData("bookdrop", at = "/bookdrop")
            File("logback-spring.xml", "/config")
          }
          ProbesWithStartup(http("/api/v1/healthcheck"), startupTimeout = 10.minutes)
        }
      }
      IngressRoute(ServiceFor(grimmory), PublicHost("books"))
    }
