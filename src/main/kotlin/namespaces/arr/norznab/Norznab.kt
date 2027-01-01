package namespaces.arr.norznab

import dsl.AppScope
import dsl.networking.Reaches
import dsl.networking.Service
import dsl.networking.Unrestricted
import dsl.pod.tcp
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.Deployment
import dsl.workloads.DeploymentStrategy
import namespaces.arr.laligaproxy.LaligaProxy
import namespaces.databases.valkey.ValkeyDatabase
import namespaces.databases.valkey.ValkeyUrls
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
    Unrestricted()
    val norznab = Deployment {
      Reaches(LaligaProxy.proxy, LaligaProxy.advisor)
      strategy = DeploymentStrategy.RECREATE
      Container(Images.NORZNAB) {
        Port(3000)
        Env {
          SealedSecret(NorznabSecret.entries)
          Variables(
              "DON_TORRENT_BASE_URL" to "https://dontorrent.bargains",
              "FALLBACK_PROXY_URL" to LaligaProxy.proxy.url,
              "ROUTE_ADVISOR_URL" to LaligaProxy.advisor.url,
          )
          ValkeyUrls("REDIS_URL" to ValkeyDatabase.NORZNAB)
        }
        StandardProbes(tcp())
      }
    }
    Service(api, exposing = norznab)
  }
}
