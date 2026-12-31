package namespaces.arr.norznab

import dsl.AppScope
import dsl.networking.Service
import dsl.pod.tcp
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.Deployment
import dsl.workloads.DeploymentStrategy
import namespaces.arr.laligaproxy.LaligaProxy
import namespaces.databases.valkey.Valkey
import namespaces.databases.valkey.ValkeyDatabase
import platform.Cluster
import platform.Namespace
import platform.NasApp
import platform.Port
import platform.StandardProbes
import platform.Variables
import versions.Images

object Norznab : NasApp("norznab", Namespace.ARR) {
  private val api = service(3000)

  override fun AppScope.declare(cluster: Cluster) {
    val laliga = LaligaProxy.bypass
    val valkey = Valkey[ValkeyDatabase.NORZNAB]
    val valkeyPassword = SealedSecret(valkey.password())
    val norznab = Deployment {
      strategy = DeploymentStrategy.RECREATE
      Container(Images.NORZNAB) {
        Port(3000)
        Env {
          SealedSecret(NorznabSecret.entries)
          Variables(
              "DON_TORRENT_BASE_URL" to "https://dontorrent.bargains",
              "FALLBACK_PROXY_URL" to laliga.proxyUrl,
              "ROUTE_ADVISOR_URL" to laliga.advisorUrl,
          )
          Secret(valkeyPassword)
          Value("REDIS_URL", valkey.url)
        }
        StandardProbes(tcp())
      }
    }
    Service(api, exposing = norznab)
  }
}
