package namespaces.arr.laligaproxy

import dsl.RootScope
import dsl.networking.Service
import dsl.networking.ServiceRef
import dsl.pod.http
import dsl.workloads.Deployment
import dsl.workloads.DeploymentStrategy
import platform.App
import platform.Namespace
import platform.StandardProbes
import platform.Variables

private const val PROXY_PORT = 8888
private const val ADVISOR_PORT = 9090

/**
 * A way around LaLiga's IP blocks during football matches: an HTTP proxy that leaves through the
 * VPN only while a block is on, and an advisor telling whether one is on right now.
 */
class LaligaBypass internal constructor(host: String) {
  val proxyUrl = "http://$host:$PROXY_PORT"
  val advisorUrl = "http://$host:$ADVISOR_PORT"
}

context(_: RootScope)
fun LaligaProxy(image: String, vpn: ServiceRef): LaligaBypass =
    App("laliga-proxy", Namespace.ARR) {
      val proxy = Deployment {
        strategy = DeploymentStrategy.RECREATE
        Container(image) {
          Port("http-proxy", PROXY_PORT)
          Port("health", ADVISOR_PORT)
          Env {
            Variables(
                // hayahora.futbol monitors thousands of IPs per ISP; only the ones that matter
                // count: our ISP's and the Cloudflare range hosting api.radarr.video, torrentio…
                "LALIGA_PROXY_HAYAHORA_ISPS" to "Vodafone",
                "LALIGA_PROXY_HAYAHORA_NETWORKS" to "188.114.96.0/23",
                // Where to chain the requests while LaLiga is blocking.
                "LALIGA_PROXY_UPSTREAM" to "${vpn.host}:${vpn.port}",
            )
          }
          Requests(cpu = "10m", memory = "16Mi")
          Limits(cpu = "200m", memory = "64Mi")
          StandardProbes(http("/healthz", port = ADVISOR_PORT))
        }
      }
      LaligaBypass(Service.exposing(proxy).host)
    }
