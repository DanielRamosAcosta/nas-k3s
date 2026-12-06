package namespaces.media.navidrome

import dsl.App
import dsl.Namespace
import dsl.RootScope
import dsl.networking.IngressRoute
import dsl.networking.PublicHost
import dsl.networking.ServiceFor
import dsl.pod.http
import dsl.workloads.Deployment

context(_: RootScope)
fun Navidrome(image: String) =
    App("navidrome", Namespace.MEDIA) {
      val host = PublicHost("music")
      val navidrome = Deployment {
        Container(image) {
          Port(4533, scrape = true)
          Env {
            ConfigMap(
                "ND_BASEURL" to host.url,
                "ND_ENABLETRANSCODINGCONFIG" to true,
                "ND_PROMETHEUS_ENABLED" to true,
            )
            SealedSecret(Secrets.navidrome)
          }
          Mounts {
            MediaLibrary("music/library", at = "/library", readOnly = true)
            AppData("data", at = "/data")
          }
          StandardProbes(http("/ping"))
        }
      }
      IngressRoute(ServiceFor(navidrome), host)
    }
