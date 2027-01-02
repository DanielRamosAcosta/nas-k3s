package dsl.pod

import dsl.RootScope
import tools.jackson.databind.JsonNode

context(root: RootScope)
fun RequireOwnUserNamespace() {
  val undeclared =
      root.apps
          .flatMap { it.objects }
          .filter { workload -> podSpec(workload)?.let(::leavesUsersOpen) == true }
          .map { it.metadata.name }
  check(undeclared.isEmpty()) {
    "Pods on the user namespace of the host without HostUsers(): $undeclared"
  }
}

/** Kubernetes does not allow a user namespace with the network or the processes of the host. */
private fun leavesUsersOpen(podSpec: JsonNode) =
    listOf("hostUsers", "hostNetwork", "hostPID").none(podSpec::has)
