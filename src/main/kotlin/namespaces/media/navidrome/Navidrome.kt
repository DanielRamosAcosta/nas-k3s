package namespaces.media.navidrome

import dsl.App
import dsl.RootScope
import dsl.networking.Service
import dsl.pod.http
import dsl.prometheus.Scrape
import dsl.sealedsecrets.SealedSecret
import dsl.traefik.IngressRoute
import dsl.workloads.Deployment
import platform.App
import platform.AppData
import platform.MediaLibrary
import platform.Namespace
import platform.Port
import platform.PublicHost
import platform.StandardProbes
import platform.Variables
import platform.publishing

context(_: RootScope)
fun Navidrome(image: String) =
    App("navidrome", Namespace.MEDIA) {
      val host = PublicHost("music")
      val navidrome = Deployment {
        Container(image) {
          Port(4533)
          Scrape(4533)
          Env {
            Variables(
                "ND_BASEURL" to host.url,
                "ND_ENABLETRANSCODINGCONFIG" to true,
                "ND_PROMETHEUS_ENABLED" to true,
            )
            SealedSecret(NavidromeSecret.entries)
          }
          Mounts {
            MediaLibrary("music/library", at = "/library", readOnly = true)
            AppData("data", at = "/data")
          }
          StandardProbes(http("/ping"))
        }
      }
      IngressRoute.publishing(Service.exposing(navidrome), at = host)
    }
