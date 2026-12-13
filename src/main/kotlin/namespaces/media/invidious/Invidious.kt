package namespaces.media.invidious

import dsl.RootScope
import dsl.config.Naming
import dsl.config.toJson
import dsl.networking.Service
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
import platform.Namespace
import platform.Port
import platform.PublicHost
import platform.StandardProbes
import platform.Template
import platform.publishing

context(_: RootScope)
fun Invidious(
    image: String,
    companionImage: String,
    database: DatabaseServer<PostgresUser>,
) =
    App("invidious", Namespace.MEDIA) {
      val host = PublicHost("invidious")
      val db = database.login(PostgresUser.INVIDIOUS)
      val secret = SealedSecret(InvidiousSecret.entries, clusterWide = true)
      val dbPasswordVariable = "DB_PASSWORD"

      val companion =
          Deployment("companion") {
            Container(companionImage) {
              Port(8282)
              // Shared with Invidious, which owns it: both sides must hold the same key.
              Env {
                Secret(
                    "SERVER_SECRET_KEY",
                    secret,
                    key = InvidiousSecret.INVIDIOUS_COMPANION_KEY.key,
                )
              }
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
      val companionService = Service.exposing(companion)

      val invidious = Deployment {
        Container(image) {
          Port(3000)
          Mounts {
            Template(
                "config.json",
                at = "/invidious/config/config.yml",
                content =
                    toJson(
                        invidiousConfig(db, dbPasswordVariable, host, companionService),
                        Naming.SNAKE_CASE,
                    ),
            ) {
              Secret(secret)
              DatabasePassword(dbPasswordVariable, db)
            }
          }
          StandardProbes(tcp())
        }
      }
      IngressRoute.publishing(Service.exposing(invidious), at = host)
    }
