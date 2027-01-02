package dsl.networking

import dsl.AppScope
import dsl.RootScope
import dsl.labelSelector
import dsl.toManifest
import io.fabric8.kubernetes.api.model.IntOrString
import io.fabric8.kubernetes.api.model.Service
import io.fabric8.kubernetes.api.model.networking.v1.NetworkPolicy
import io.fabric8.kubernetes.api.model.networking.v1.NetworkPolicyBuilder
import io.fabric8.kubernetes.api.model.networking.v1.NetworkPolicyEgressRule
import io.fabric8.kubernetes.api.model.networking.v1.NetworkPolicyEgressRuleBuilder
import io.fabric8.kubernetes.api.model.networking.v1.NetworkPolicyIngressRule
import io.fabric8.kubernetes.api.model.networking.v1.NetworkPolicyIngressRuleBuilder
import io.fabric8.kubernetes.api.model.networking.v1.NetworkPolicyPeer
import io.fabric8.kubernetes.api.model.networking.v1.NetworkPolicyPeerBuilder
import io.fabric8.kubernetes.api.model.networking.v1.NetworkPolicyPort
import io.fabric8.kubernetes.api.model.networking.v1.NetworkPolicyPortBuilder

private const val DNS_PORT = 53
private const val API_SERVER_PORT = 6443

private val serviceHost = Regex("""(?<![\w.-])[\w-]+\.[\w-]+\.svc\.cluster\.local""")

data class PodSelector(val namespace: String, val labels: Map<String, String>)

/** What the permissions that no app spells out with [Reaches] lead to. */
class ClusterNetwork(
    val dns: PodSelector,
    node: String,
    val ingressController: PodSelector,
    val metricsCollector: PodSelector,
) {
  internal val nodeAddress = "$node/32"

  // Policies are evaluated once kube-proxy has replaced the address of the Service.
  internal val apiServer = IpBlock(nodeAddress, port = API_SERVER_PORT)
}

internal class NetworkedPod(
    val name: String,
    val selector: PodSelector,
    val network: PodNetwork,
    val scrapedPorts: List<Int>,
    val hostNetwork: Boolean = false,
)

private data class Port(val number: Int?, val protocol: String = "TCP")

private val dnsPorts = listOf(Port(DNS_PORT, "UDP"), Port(DNS_PORT))

private data class Endpoint(val pods: PodSelector, val port: Port)

private data class Connection(val from: PodSelector, val to: Endpoint)

/** For the pods of the [namespace] with no policy of their own, whoever creates them. */
context(scope: AppScope)
fun DenyByDefault(namespace: String) {
  scope.add(networkPolicy("deny-by-default-$namespace", PodSelector(namespace, emptyMap())))
}

context(root: RootScope)
fun NetworkPolicies(cluster: ClusterNetwork) {
  val policies = PolicyGenerator(root.apps, cluster)
  policies.checkEveryMentionIsDeclared()
  root.apps.forEach { app ->
    app.pods.filterNot { it.hostNetwork }.forEach { app.add(policies.policyOf(it)) }
  }
}

private class PolicyGenerator(
    private val apps: List<AppScope>,
    private val cluster: ClusterNetwork,
) {
  private val pods = apps.flatMap { it.pods }

  private val services = apps.flatMap { it.servicesByHost().entries }.associate { it.toPair() }

  private val onHostNetwork = pods.filter { it.hostNetwork }.map { it.selector }.toSet()

  private val connections =
      (apps.flatMap { it.routed }.map { Connection(cluster.ingressController, endpointOf(it)) } +
              pods.flatMap(::connectionsOf))
          .distinct()

  private fun connectionsOf(pod: NetworkedPod) =
      pod.scrapedPorts.map {
        Connection(cluster.metricsCollector, Endpoint(pod.selector, Port(it)))
      } + pod.network.destinations.mapNotNull(::endpointOf).map { Connection(pod.selector, it) }

  fun policyOf(pod: NetworkedPod) =
      networkPolicy(
          pod.name,
          pod.selector,
          ingress = dnsClients(pod) + fromAnywhere(pod) + fromClients(pod),
          egress = egressOf(pod),
      )

  private fun dnsClients(pod: NetworkedPod) =
      if (pod.selector == cluster.dns) listOf(ingress(everyPod(), dnsPorts)) else emptyList()

  private fun fromAnywhere(pod: NetworkedPod): List<NetworkPolicyIngressRule> {
    val ports = pod.network.publicPorts.map { Port(it) }
    return if (ports.isEmpty()) emptyList() else listOf(ingress(IpBlock("0.0.0.0/0").peer(), ports))
  }

  private fun fromClients(pod: NetworkedPod) =
      connections
          .filter { it.to.pods == pod.selector }
          .groupBy({ it.from }, { it.to.port })
          .map { (client, ports) -> ingress(peer(client), ports) }

  /**
   * Only full names are recognized, so a missing [Reaches] towards a short one, or inside the same
   * app, is not caught here.
   */
  fun checkEveryMentionIsDeclared() {
    val undeclared = apps.flatMap { app ->
      val declared =
          app.pods
              .flatMap { it.network.destinations }
              .filterIsInstance<ServiceRef>()
              .map { it.host }
      val ofOtherApps = services.keys - app.servicesByHost().keys
      (app.mentionedHosts() intersect ofOtherApps).minus(declared).map { "${app.name} -> $it" }
    }
    check(undeclared.isEmpty()) { "Connections used but not declared with Reaches: $undeclared" }
  }

  private fun egressOf(pod: NetworkedPod): List<NetworkPolicyEgressRule> {
    val servers = connections.filter { it.from == pod.selector }.map { it.to }
    val blocks = pod.network.destinations.mapNotNull(::blockOf).distinct()
    if (blocks.isEmpty() && servers.isEmpty()) return emptyList()
    return listOf(egress(peer(cluster.dns), dnsPorts)) +
        servers.map { egress(serverPeer(it.pods), listOf(it.port)) } +
        blocks.map { egress(it.peer(), listOf(Port(it.port, if (it.udp) "UDP" else "TCP"))) }
  }

  private fun serverPeer(pods: PodSelector) =
      if (pods in onHostNetwork) IpBlock(cluster.nodeAddress).peer() else peer(pods)

  private fun blockOf(destination: Destination): IpBlock? =
      when (destination) {
        is IpBlock -> destination
        is ApiServer -> cluster.apiServer
        is ServiceRef,
        is PodPort -> null
      }

  private fun endpointOf(destination: Destination): Endpoint? =
      when (destination) {
        is ServiceRef -> endpointOf(destination)
        is PodPort -> Endpoint(destination.pods, Port(destination.port))
        is IpBlock,
        is ApiServer -> null
      }

  private fun endpointOf(ref: ServiceRef): Endpoint {
    val service =
        checkNotNull(services[ref.host]) {
          "No app emits the Service '${ref.name}' of '${ref.namespace}'"
        }
    val port =
        checkNotNull(service.spec.ports.find { it.port == ref.port }) {
          "Service '${ref.name}' has no port ${ref.port}"
        }
    return Endpoint(
        PodSelector(ref.namespace, service.spec.selector),
        Port(port.targetPort.intVal, port.protocol ?: "TCP"),
    )
  }
}

private fun AppScope.servicesByHost() =
    (objects.filterIsInstance<Service>() + chartServices).associateBy {
      "${it.metadata.name}.${it.metadata.namespace ?: namespace}.svc.cluster.local"
    }

private fun AppScope.mentionedHosts() =
    objects
        // Traefik is who follows the names in its own resources.
        .filterNot { it.apiVersion.startsWith("traefik.io/") }
        .flatMap { obj -> serviceHost.findAll(toManifest(obj)).map { it.value } }
        .toSet()

private fun networkPolicy(
    name: String,
    pods: PodSelector,
    ingress: List<NetworkPolicyIngressRule> = emptyList(),
    egress: List<NetworkPolicyEgressRule> = emptyList(),
): NetworkPolicy =
    NetworkPolicyBuilder()
        .withNewMetadata()
        .withName(name)
        .withNamespace(pods.namespace)
        .endMetadata()
        .withNewSpec()
        .withPodSelector(labelSelector(pods.labels))
        .withPolicyTypes("Ingress", "Egress")
        .withIngress(ingress)
        .withEgress(egress)
        .endSpec()
        .build()

private fun ingress(from: NetworkPolicyPeer, ports: List<Port>): NetworkPolicyIngressRule =
    NetworkPolicyIngressRuleBuilder().withFrom(from).withPorts(ports.map(::policyPort)).build()

private fun egress(to: NetworkPolicyPeer, ports: List<Port>): NetworkPolicyEgressRule =
    NetworkPolicyEgressRuleBuilder().withTo(to).withPorts(ports.map(::policyPort)).build()

private fun everyPod(): NetworkPolicyPeer =
    NetworkPolicyPeerBuilder().withNamespaceSelector(labelSelector(emptyMap())).build()

private fun peer(pods: PodSelector): NetworkPolicyPeer =
    NetworkPolicyPeerBuilder()
        .withNamespaceSelector(
            labelSelector(mapOf("kubernetes.io/metadata.name" to pods.namespace))
        )
        .withPodSelector(labelSelector(pods.labels))
        .build()

private fun IpBlock.peer(): NetworkPolicyPeer =
    NetworkPolicyPeerBuilder()
        .withNewIpBlock()
        .withCidr(cidr)
        .withExcept(except)
        .endIpBlock()
        .build()

private fun policyPort(port: Port): NetworkPolicyPort =
    NetworkPolicyPortBuilder()
        .withProtocol(port.protocol)
        .withPort(port.number?.let(::IntOrString))
        .build()
