package namespaces.arr.laligaproxy

import dsl.AppScope
import dsl.networking.Service
import dsl.networking.Unrestricted
import dsl.pod.Mi
import dsl.pod.http
import dsl.pod.m
import dsl.workloads.Deployment
import dsl.workloads.DeploymentStrategy
import namespaces.system.gluetun.Gluetun
import platform.Cluster
import platform.Namespace
import platform.NasApp
import platform.StandardProbes
import platform.Variables
import versions.Images

private const val PROXY_PORT = 8888
private const val ADVISOR_PORT = 9090

class LaligaBypass internal constructor(host: String) {
  val proxyUrl = "http://$host:$PROXY_PORT"
  val advisorUrl = "http://$host:$ADVISOR_PORT"
}

object LaligaProxy : NasApp("laliga-proxy", Namespace.ARR) {
  private val api = service(PROXY_PORT)
  val bypass = LaligaBypass(api.host)

  override fun AppScope.declare(cluster: Cluster) {
    Unrestricted()
    val proxy = Deployment {
      strategy = DeploymentStrategy.RECREATE
      Container(Images.LALIGA_PROXY) {
        Port("http-proxy", PROXY_PORT)
        Port("health", ADVISOR_PORT)
        Env {
          Variables(
              "LALIGA_PROXY_HAYAHORA_ISPS" to "Vodafone",
              "LALIGA_PROXY_HAYAHORA_NETWORKS" to "188.114.96.0/23",
              "LALIGA_PROXY_UPSTREAM" to Gluetun.api.endpoint,
          )
        }
        Requests(cpu = 10.m, memory = 16.Mi)
        Limits(cpu = 200.m, memory = 64.Mi)
        StandardProbes(http("/healthz", port = ADVISOR_PORT))
      }
    }
    Service(api, exposing = proxy)
  }
}
