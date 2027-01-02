package dsl.pod

import dsl.RootScope
import tools.jackson.databind.JsonNode

context(root: RootScope)
fun RequireMemoryLimits() {
  val unlimited =
      root.podSpecs().flatMap { (workload, pod) ->
        pod.containers().filterNot(::hasMemoryLimit).map {
          "$workload/${it.path("name").asString()}"
        }
      }
  check(unlimited.isEmpty()) { "Containers without Memory(typical, max): $unlimited" }
}

private fun JsonNode.containers() = path("containers") + path("initContainers")

private fun hasMemoryLimit(container: JsonNode) =
    listOf("requests", "limits").all { container.at("/resources/$it").has("memory") }
