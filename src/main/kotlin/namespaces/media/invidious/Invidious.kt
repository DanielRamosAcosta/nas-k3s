package namespaces.media.invidious

import dsl.App
import dsl.RootScope
import dsl.networking.ServiceFor
import dsl.pod.HostPathType
import dsl.pod.tcp
import dsl.sealedsecrets.SealedSecret
import dsl.traefik.IngressRoute
import dsl.workloads.Deployment
import namespaces.databases.DatabasePassword
import namespaces.databases.DatabaseServer
import namespaces.databases.postgres.PostgresUser
import platform.App
import platform.AppData
import platform.IngressRoute
import platform.Namespace
import platform.Port
import platform.PublicHost
import platform.StandardProbes
import platform.Template

context(_: RootScope)
fun Invidious(
    image: String,
    companionImage: String,
    database: DatabaseServer<PostgresUser>,
) =
    App("invidious", Namespace.MEDIA) {
      val invidious = Deployment {
        Container(image) {
          Port(3000)
          Mounts {
            Template("config.json", at = "/invidious/config/config.yml") {
              SealedSecret(Secrets.invidious, clusterWide = true)
              DatabasePassword("DB_PASSWORD", database.login(PostgresUser.INVIDIOUS))
            }
          }
          StandardProbes(tcp())
        }
      }
      IngressRoute(ServiceFor(invidious), PublicHost("invidious"))

      val companion =
          Deployment("companion") {
            Container(companionImage) {
              Port(8282)
              Env { SealedSecret(Secrets.companion, purpose = "companion") }
              Mounts {
                AppData(
                    "companion-cache",
                    at = "/var/tmp/youtubei.js",
                    type = HostPathType.DIRECTORY_OR_CREATE,
                )
              }
              StandardProbes(tcp())
            }
          }
      ServiceFor(companion)
    }
