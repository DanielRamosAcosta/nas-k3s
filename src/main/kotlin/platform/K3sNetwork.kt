package platform

import dsl.AppScope
import dsl.RootScope
import dsl.networking.ApiServer
import dsl.networking.DenyByDefault
import dsl.networking.ForeignPods
import dsl.networking.IpBlock
import dsl.networking.PodSelector
import dsl.networking.ReachableFromAnywhere
import dsl.networking.Reaches
import dsl.networking.ServiceRef

private const val DNS_PORT = 53

internal val kubelet = IpBlock("$NODE/32", port = 10250)

/** The network of the pods that k3s deploys by itself, and of those that nobody declares. */
context(_: RootScope)
internal fun K3sNetwork() {
  App("k3s-network", Namespace.KUBE_SYSTEM) {
    ForeignPods("coredns", CoreDns.pods) {
      Reaches(ApiServer, Internet.udp(DNS_PORT), Internet.tcp(DNS_PORT))
    }
    ForeignPods("metrics-server", k3sPods("k8s-app" to "metrics-server")) {
      Reaches(ApiServer, kubelet)
    }
    ForeignPods("local-path-provisioner", k3sPods("app" to "local-path-provisioner")) {
      Reaches(ApiServer)
    }
    (Namespace.entries.map { it.value } + "default").forEach { DenyByDefault(it) }
  }
}

/** The pod with which k3s publishes a Service of type LoadBalancer on the node. */
context(_: AppScope)
fun LoadBalancerPod(service: ServiceRef) {
  ForeignPods(
      "svclb-${service.name}",
      k3sPods(
          "svccontroller.k3s.cattle.io/svcname" to service.name,
          "svccontroller.k3s.cattle.io/svcnamespace" to service.namespace,
      ),
  ) {
    ReachableFromAnywhere(service.port)
    Reaches(service)
  }
}

internal fun k3sPods(vararg labels: Pair<String, String>) =
    PodSelector(Namespace.KUBE_SYSTEM.value, mapOf(*labels))
