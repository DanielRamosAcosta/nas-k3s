package namespaces.arr.norznab

import dsl.App
import dsl.RootScope
import dsl.networking.Service
import dsl.pod.tcp
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.Deployment
import dsl.workloads.DeploymentStrategy
import namespaces.arr.laligaproxy.LaligaBypass
import namespaces.databases.valkey.ValkeyDatabase
import namespaces.databases.valkey.ValkeyServer
import platform.App
import platform.Namespace
import platform.Port
import platform.StandardProbes
import platform.Variables

context(_: RootScope)
fun Norznab(image: String, cache: ValkeyServer, laliga: LaligaBypass) =
    App("norznab", Namespace.ARR) {
      val norznab = Deployment {
        strategy = DeploymentStrategy.RECREATE
        Container(image) {
          Port(3000)
          Env {
            SealedSecret(NorznabSecret.entries)
            Variables(
                "DON_TORRENT_BASE_URL" to "https://dontorrent.bargains",
                "FALLBACK_PROXY_URL" to laliga.proxyUrl,
                "REDIS_URL" to cache.database(ValkeyDatabase.NORZNAB).url,
                "ROUTE_ADVISOR_URL" to laliga.advisorUrl,
            )
          }
          StandardProbes(tcp())
        }
      }
      Service.exposing(norznab)
    }
