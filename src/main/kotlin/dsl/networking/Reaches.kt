package dsl.networking

import dsl.pod.PodScope

interface Reachable {
  val destination: Destination
}

sealed interface Destination

class IpBlock(
    val ranges: List<String>,
    val except: List<String> = emptyList(),
    val port: Int,
    val udp: Boolean = false,
) : Reachable, Destination {
  override val destination
    get() = this
}

/** Opens both ends: the egress of this pod and the ingress of the one it connects to. */
fun PodScope.Reaches(vararg targets: Reachable) {
  destinations += targets.map { it.destination }
}
