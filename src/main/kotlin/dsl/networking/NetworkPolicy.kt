package dsl.networking

import dsl.AppScope
import dsl.RootScope
import dsl.objectMeta
import dsl.toManifest
import io.fabric8.kubernetes.api.model.IntOrString
import io.fabric8.kubernetes.api.model.LabelSelectorBuilder
import io.fabric8.kubernetes.api.model.Service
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

data class PodSelector(val namespace: String, val labels: Map<String, String>)

/** What the permissions that no app spells out with [Reaches] lead to. */
class ClusterNetwork(
    val dns: PodSelector,
    val node: String,
    val ingressController: PodSelector,
    val metricsCollector: PodSelector,
) {
  internal val nodeAddress = listOf("$node/32")

  // Policies are evaluated once kube-proxy has replaced the address of the Service.
  internal val apiServer = IpBlock(nodeAddress, port = API_SERVER_PORT)
}

internal class NetworkedPod(
    val name: String,
    val selector: PodSelector,
    val destinations: List<Destination>,
    val usesApiServer: Boolean,
    val scrapedPorts: List<Int>,
    val hostNetwork: Boolean = false,
    val publicPorts: List<Int> = emptyList(),
)

private data class Port(val number: Int?, val protocol: String = "TCP")

private val dnsPorts = listOf(Port(DNS_PORT, "UDP"), Port(DNS_PORT))

private data class Connection(val from: PodSelector, val to: PodSelector, val port: Port)

private data class Endpoint(val pods: PodSelector, val port: Port)

/** For the pods of the [namespace] with no policy of their own, whoever creates them. */
context(scope: AppScope)
fun DenyByDefault(namespace: String) {
  scope.add(
      NetworkPolicyBuilder()
          .withMetadata(objectMeta("deny-by-default-$namespace"))
          .editMetadata()
          .withNamespace(namespace)
          .endMetadata()
          .withNewSpec()
          .withPodSelector(labelSelector(emptyMap()))
          .withPolicyTypes("Ingress", "Egress")
          .endSpec()
          .build()
  )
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
  private val routed = apps.flatMap { it.routed }.map(::endpointOf)

  private val clients: Map<PodSelector, Map<PodSelector, List<Port>>> =
      (routed.map { Connection(cluster.ingressController, it.pods, it.port) } +
              apps.flatMap { it.pods }.flatMap(::connectionsOf))
          .distinct()
          .groupBy { it.to }
          .mapValues { (_, connections) -> connections.groupBy({ it.from }, { it.port }) }

  private val onHostNetwork =
      apps.flatMap { it.pods }.filter { it.hostNetwork }.map { it.selector }.toSet()

  private val scraped =
      apps
          .flatMap { it.pods }
          .flatMap { pod -> pod.scrapedPorts.map { Endpoint(pod.selector, Port(it)) } }

  private fun opensByRole(pod: NetworkedPod) =
      when (pod.selector) {
        cluster.metricsCollector -> scraped
        cluster.ingressController -> routed
        else -> emptyList()
      }

  private fun connectionsOf(pod: NetworkedPod) =
      pod.scrapedPorts.map { Connection(cluster.metricsCollector, pod.selector, Port(it)) } +
          pod.destinations.mapNotNull(::endpointOf).map {
            Connection(pod.selector, it.pods, it.port)
          }

  fun policyOf(pod: NetworkedPod) =
      NetworkPolicyBuilder()
          .withMetadata(objectMeta(pod.name))
          .editMetadata()
          .withNamespace(pod.selector.namespace)
          .endMetadata()
          .withNewSpec()
          .withPodSelector(labelSelector(pod.selector.labels))
          .withPolicyTypes("Ingress", "Egress")
          .withIngress(
              dnsClients(pod) +
                  fromAnywhere(pod) +
                  clients[pod.selector].orEmpty().map { (pods, ports) ->
                    ingress(listOf(peer(pods)), ports)
                  }
          )
          .withEgress(egressOf(pod))
          .endSpec()
          .build()

  private fun dnsClients(pod: NetworkedPod) =
      if (pod.selector == cluster.dns) listOf(ingress(listOf(everyPod()), dnsPorts))
      else emptyList()

  private fun fromAnywhere(pod: NetworkedPod) =
      if (pod.publicPorts.isEmpty()) emptyList()
      else listOf(ingress(IpBlock(listOf("0.0.0.0/0")).peers(), pod.publicPorts.map { Port(it) }))

  /**
   * Only full names are recognized, so a missing [Reaches] towards a short one, or inside the same
   * app, is not caught here.
   */
  fun checkEveryMentionIsDeclared() {
    val manifests = apps.associateWith { app ->
      // Traefik is who follows the names in its own resources.
      app.objects
          .filterNot { it.apiVersion.startsWith("traefik.io/") }
          .joinToString("\n", transform = ::toManifest)
    }
    val undeclared = apps.flatMap { server ->
      server.services().flatMap { service ->
        val host = "${service.metadata.name}.${server.namespace}.svc.cluster.local"
        val mention = Regex("""(?<![\w.-])${Regex.escape(host)}""")
        apps
            .filter { it != server }
            .filter { mention.containsMatchIn(manifests.getValue(it)) }
            .filterNot { it.reaches(service.metadata.name, server.namespace) }
            .map { "${it.name} -> $host" }
      }
    }
    check(undeclared.isEmpty()) { "Connections used but not declared with Reaches: $undeclared" }
  }

  private fun AppScope.reaches(service: String, namespace: String) =
      pods
          .flatMap { it.destinations }
          .any { it is ServiceRef && it.name == service && it.namespace == namespace }

  private fun egressOf(pod: NetworkedPod): List<NetworkPolicyEgressRule> {
    val api = if (pod.usesApiServer) listOf(cluster.apiServer) else emptyList()
    val blocks = (pod.destinations + api).filterIsInstance<IpBlock>().distinct()
    val endpoints = pod.destinations.mapNotNull(::endpointOf) + opensByRole(pod)
    if (blocks.isEmpty() && endpoints.isEmpty()) return emptyList()
    val dns = egress(listOf(peer(cluster.dns)), dnsPorts)
    return listOf(dns) +
        endpoints.distinct().map { egress(peersOf(it.pods), listOf(it.port)) } +
        blocks.map { egress(it.peers(), listOf(Port(it.port, if (it.udp) "UDP" else "TCP"))) }
  }

  private fun peersOf(pods: PodSelector) =
      if (pods in onHostNetwork) IpBlock(cluster.nodeAddress).peers() else listOf(peer(pods))

  private fun endpointOf(destination: Destination): Endpoint? =
      when (destination) {
        is ServiceRef -> endpointOf(destination)
        is PodPort -> Endpoint(destination.pods, Port(destination.port))
        is IpBlock -> null
      }

  private fun endpointOf(ref: ServiceRef): Endpoint {
    val owner = apps.find { app ->
      app.namespace == ref.namespace && app.services().any { it.metadata.name == ref.name }
    }
    checkNotNull(owner) { "No app emits the Service '${ref.name}' of '${ref.namespace}'" }
    val spec = owner.services().single { it.metadata.name == ref.name }.spec
    val port =
        checkNotNull(spec.ports.find { it.port == ref.port }) {
          "Service '${ref.name}' has no port ${ref.port}"
        }
    return Endpoint(
        PodSelector(ref.namespace, spec.selector),
        Port(port.targetPort.intVal, port.protocol ?: "TCP"),
    )
  }
}

private fun AppScope.services() = objects.filterIsInstance<Service>() + chartServices

private fun ingress(from: List<NetworkPolicyPeer>, ports: List<Port>): NetworkPolicyIngressRule =
    NetworkPolicyIngressRuleBuilder().withFrom(from).withPorts(ports.map(::policyPort)).build()

private fun egress(to: List<NetworkPolicyPeer>, ports: List<Port>): NetworkPolicyEgressRule =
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

private fun IpBlock.peers(): List<NetworkPolicyPeer> = ranges.map {
  NetworkPolicyPeerBuilder().withNewIpBlock().withCidr(it).withExcept(except).endIpBlock().build()
}

private fun policyPort(port: Port): NetworkPolicyPort =
    NetworkPolicyPortBuilder()
        .withProtocol(port.protocol)
        .withPort(port.number?.let(::IntOrString))
        .build()

private fun labelSelector(labels: Map<String, String>) =
    LabelSelectorBuilder().addToMatchLabels(labels).build()
