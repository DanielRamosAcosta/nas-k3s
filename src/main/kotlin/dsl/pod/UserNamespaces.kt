package dsl.pod

import dsl.RootScope
import tools.jackson.databind.JsonNode

context(root: RootScope)
fun RequireOwnUserNamespace() {
  val undeclared = root.podSpecs().filter { (_, pod) -> leavesUsersOpen(pod) }.map { it.first }
  check(undeclared.isEmpty()) {
    "Pods on the user namespace of the host without HostUsers(): $undeclared"
  }
}

/** Kubernetes does not allow a user namespace with the network or the processes of the host. */
private fun leavesUsersOpen(pod: JsonNode) =
    !pod.has("hostUsers") && listOf("hostNetwork", "hostPID").none { pod.path(it).asBoolean(false) }
