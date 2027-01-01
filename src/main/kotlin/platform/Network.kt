package platform

import dsl.networking.ClusterNetwork
import dsl.networking.IpBlock
import dsl.networking.PodPort
import dsl.networking.PodSelector

private const val NODE = "192.168.1.200"

private val PRIVATE_RANGES =
    listOf("10.0.0.0/8", "100.64.0.0/10", "169.254.0.0/16", "172.16.0.0/12", "192.168.0.0/16")

object Internet {
  val https = tcp(443)
  val anyTcpPort = outside(port = null)
  val anyUdpPort = outside(port = null, udp = true)

  fun tcp(port: Int) = outside(port)

  fun udp(port: Int) = outside(port, udp = true)

  private fun outside(port: Int?, udp: Boolean = false) =
      IpBlock(listOf("0.0.0.0/0"), except = PRIVATE_RANGES, port, udp)
}

/** k3s deploys it, and annotates it to be scraped. */
object CoreDns {
  internal val pods = PodSelector(Namespace.KUBE_SYSTEM.value, mapOf("k8s-app" to "kube-dns"))
  val metrics = PodPort(pods, 9153)
}

internal fun nasNetwork(cluster: Cluster) =
    ClusterNetwork(
        dns = CoreDns.pods,
        node = NODE,
        ingressController = cluster.all<IngressController>().single().ingressPods,
        metricsCollector = cluster.all<MetricsCollector>().single().collectorPods,
    )
