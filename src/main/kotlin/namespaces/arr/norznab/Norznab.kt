package namespaces.arr.norznab

import dsl.App
import dsl.RootScope
import dsl.networking.Service
import dsl.pod.tcp
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.Deployment
import dsl.workloads.DeploymentStrategy
import platform.App
import platform.Namespace
import platform.Port
import platform.StandardProbes
import platform.Variables

context(_: RootScope)
fun Norznab(image: String) =
    App("norznab", Namespace.ARR) {
      val norznab = Deployment {
        strategy = DeploymentStrategy.RECREATE
        Container(image) {
          Port(3000)
          Env {
            SealedSecret(Secrets.norznab)
            Variables(
                "DON_TORRENT_BASE_URL" to "https://dontorrent.channel",
                "DON_TORRENT_TOR_PROXY" to "http://tor-proxy.arr.svc.cluster.local:8118",
                "DON_TORRENT_USE_ONION" to false,
                "DON_TORRENT_USE_TOR" to true,
                "MARCIANO_TORRENT_BASE_URL" to "https://marcianotorrent.net",
                "REQUEST_TIMEOUT_MS" to 120000,
            )
          }
          StandardProbes(tcp())
        }
      }
      Service.exposing(norznab)
    }
