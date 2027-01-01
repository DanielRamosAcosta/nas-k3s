package dsl.networking

import dsl.K8sDsl

interface Reachable {
  val destination: Destination
}

sealed interface Destination : Reachable {
  override val destination: Destination
    get() = this
}

/** With no [port], every port of the protocol. */
class IpBlock(
    val cidr: String,
    val except: List<String> = emptyList(),
    val port: Int? = null,
    val udp: Boolean = false,
) : Destination

/** For pods that no app of this repository emits. */
class PodPort(val pods: PodSelector, val port: Int) : Destination

object ApiServer : Destination

@K8sDsl
open class PodNetwork internal constructor() {
  internal val destinations = mutableListOf<Destination>()
  internal val publicPorts = mutableListOf<Int>()
}

/** Lets in the internet, the local network and every pod. */
fun PodNetwork.ReachableFromAnywhere(vararg ports: Int) {
  publicPorts += ports.toList()
}

/** Opens both ends: the egress of this pod and the ingress of the one it connects to. */
fun PodNetwork.Reaches(vararg targets: Reachable) {
  destinations += targets.map { it.destination }
}
