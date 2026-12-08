package namespaces.media.sftpgo

import dsl.RootScope
import dsl.config.Naming
import dsl.config.toJson
import dsl.networking.Service
import dsl.pod.http
import dsl.sealedsecrets.SealedSecret
import dsl.traefik.IngressRoute
import dsl.workloads.Deployment
import namespaces.databases.DatabasePassword
import namespaces.databases.DatabaseServer
import namespaces.databases.postgres.PostgresUser
import platform.App
import platform.ColdData
import platform.MetricsPort
import platform.Namespace
import platform.OidcProvider
import platform.Port
import platform.PublicHost
import platform.StandardProbes
import platform.publishing

/** SFTPGo's default for the web UI (WebAdmin, WebClient, REST API), the app's main port. */
private const val DEFAULT_WEB_PORT = 8080

context(_: RootScope)
fun Sftpgo(image: String, database: DatabaseServer<PostgresUser>, sso: OidcProvider) =
    App("sftpgo", Namespace.MEDIA) {
      val host = PublicHost("cloud")
      val db = database.login(PostgresUser.SFTPGO)
      val config = sftpgoConfig(db, host, sso)

      val sftpgo = Deployment {
        // Root so SFTPGo can chown uploads to each user's host uid (the Samba shares force those
        // same users); the container keeps only the capabilities that needs.
        RunAs(user = 0, group = 0)
        FsGroup(0)
        Container(image) {
          Port(DEFAULT_WEB_PORT)
          MetricsPort(config.telemetry.bindPort)
          Env {
            SealedSecret(Secrets.oidc)
            DatabasePassword("SFTPGO_DATA_PROVIDER__PASSWORD", db)
          }
          Mounts {
            ColdData("data", at = "/srv/sftpgo")
            File(
                "sftpgo.json",
                "/etc/sftpgo",
                toJson(config, naming = Naming.SNAKE_CASE),
            )
          }
          Unprivileged("CHOWN", "DAC_OVERRIDE", "FOWNER")
          RuntimeDefaultSeccomp()
          StandardProbes(http("/healthz"))
        }
      }
      IngressRoute.publishing(Service.exposing(sftpgo), at = host)
    }
