package namespaces.media.sftpgo

import dsl.App
import dsl.RootScope
import dsl.networking.ServiceFor
import dsl.pod.http
import dsl.sealedsecrets.SealedSecret
import dsl.traefik.IngressRoute
import dsl.workloads.Deployment
import namespaces.databases.DatabasePassword
import namespaces.databases.postgres.PostgresUser
import platform.App
import platform.ColdData
import platform.IngressRoute
import platform.MetricsPort
import platform.Namespace
import platform.Port
import platform.PublicHost
import platform.StandardProbes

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
