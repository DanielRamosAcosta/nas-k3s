package namespaces.media.sftpgo

import dsl.RootScope
import dsl.config.Naming
import dsl.config.toJson
import dsl.networking.ServiceFor
import dsl.networking.ServiceRef
import dsl.pod.http
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.Deployment
import namespaces.databases.DatabasePassword
import namespaces.databases.postgres.PostgresUser
import platform.App
import platform.ColdData
import platform.IngressRoute
import platform.MetricsPort
import platform.Namespace
import platform.OidcProvider
import platform.Port
import platform.PublicHost
import platform.StandardProbes

context(_: RootScope)
fun Sftpgo(image: String, database: ServiceRef, sso: OidcProvider) =
    App("sftpgo", Namespace.MEDIA) {
      val host = PublicHost("cloud")
      val config = sftpgoConfig(database, PostgresUser.SFTPGO, host, sso)

      val sftpgo = Deployment {
        RunAs(user = 0, group = 0)
        FsGroup(0)
        Container(image) {
          Port(config.webPort)
          MetricsPort(config.telemetry.bindPort)
          Env {
            SealedSecret(Secrets.oidc)
            DatabasePassword("SFTPGO_DATA_PROVIDER__PASSWORD", PostgresUser.SFTPGO)
          }
          Mounts {
            ColdData("data", at = "/srv/sftpgo")
            File(
                "sftpgo.json",
                "/etc/sftpgo",
                toJson(config, naming = Naming.SNAKE_CASE),
            )
          }
          StandardProbes(http("/healthz"))
        }
      }
      IngressRoute(ServiceFor(sftpgo), host)
    }
