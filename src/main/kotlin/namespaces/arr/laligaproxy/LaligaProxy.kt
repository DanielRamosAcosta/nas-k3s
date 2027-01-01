package namespaces.arr.laligaproxy

import dsl.AppScope
import dsl.networking.Reaches
import dsl.networking.Service
import dsl.pod.Limits
import dsl.pod.Mi
import dsl.pod.Requests
import dsl.pod.http
import dsl.pod.m
import dsl.workloads.Deployment
import dsl.workloads.DeploymentStrategy
import namespaces.system.gluetun.Gluetun
import platform.Cluster
import platform.Internet
import platform.Namespace
import platform.NasApp
import platform.StandardProbes
import platform.Variables
import versions.Images

private const val PROXY_PORT = 8888
private const val ADVISOR_PORT = 9090

object LaligaProxy : NasApp("laliga-proxy", Namespace.ARR) {
  val proxy = service(PROXY_PORT)
  val advisor = proxy.onPort(ADVISOR_PORT)

  override fun AppScope.declare(cluster: Cluster) {
    val deployment = Deployment {
      Reaches(Gluetun.api, Internet.https)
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
    Service(proxy, exposing = deployment)
  }
}
