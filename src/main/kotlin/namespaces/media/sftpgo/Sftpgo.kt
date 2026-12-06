package namespaces.media.sftpgo

import dsl.App
import dsl.Namespace
import dsl.RootScope
import dsl.config.SealedSecret
import dsl.networking.IngressRoute
import dsl.networking.PublicHost
import dsl.networking.ServiceFor
import dsl.pod.http
import dsl.workloads.Deployment
import namespaces.databases.DatabasePassword
import namespaces.databases.postgres.PostgresUser

context(_: RootScope)
fun Sftpgo(image: String) =
    App("sftpgo", Namespace.MEDIA) {
      val sftpgo = Deployment {
        RunAs(user = 0, group = 0)
        FsGroup(0)
        Container(image) {
          Port(8080)
          MetricsPort(9219)
          Env {
            SealedSecret(Secrets.oidc)
            DatabasePassword("SFTPGO_DATA_PROVIDER__PASSWORD", PostgresUser.SFTPGO)
          }
          Mounts {
            ColdData("data", at = "/srv/sftpgo")
            File("sftpgo.json", "/etc/sftpgo")
          }
          StandardProbes(http("/healthz"))
        }
      }
      IngressRoute(ServiceFor(sftpgo), PublicHost("cloud"))
    }
