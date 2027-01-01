package platform

import dsl.networking.ClusterNetwork
import dsl.networking.IpBlock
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

internal fun nasNetwork(cluster: Cluster) =
    ClusterNetwork(
        dns = PodSelector(Namespace.KUBE_SYSTEM.value, mapOf("k8s-app" to "kube-dns")),
        // Policies are evaluated once kube-proxy has replaced the address of the Service.
        apiServer = IpBlock(listOf("$NODE/32"), port = 6443),
        ingressController = cluster.all<IngressController>().single().ingressPods,
        metricsCollector = cluster.all<MetricsCollector>().single().collectorPods,
    )
