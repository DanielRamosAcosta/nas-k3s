package dsl.networking

import dsl.pod.PodScope

interface Reachable {
  val destination: Destination
}

sealed interface Destination

/** With no [port], every port of the protocol. */
class IpBlock(
    val ranges: List<String>,
    val except: List<String> = emptyList(),
    val port: Int? = null,
    val udp: Boolean = false,
) : Reachable, Destination {
  override val destination
    get() = this
}

/** For pods that no app of this repository emits. */
class PodPort(val pods: PodSelector, val port: Int) : Reachable, Destination {
  override val destination
    get() = this
}

/** Lets in the internet, the local network and every pod. */
fun PodScope.ReachableFromAnywhere(port: Int) {
  publicPorts += port
}

/** Opens both ends: the egress of this pod and the ingress of the one it connects to. */
fun PodScope.Reaches(vararg targets: Reachable) {
  destinations += targets.map { it.destination }
}
