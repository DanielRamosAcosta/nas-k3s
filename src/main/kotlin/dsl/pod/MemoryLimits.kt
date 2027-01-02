package dsl.pod

import dsl.RootScope
import dsl.manifestTree
import tools.jackson.databind.JsonNode

private val podSpecs =
    mapOf(
        "Deployment" to "/spec/template/spec",
        "StatefulSet" to "/spec/template/spec",
        "DaemonSet" to "/spec/template/spec",
        "Job" to "/spec/template/spec",
        "CronJob" to "/spec/jobTemplate/spec/template/spec",
    )

context(root: RootScope)
fun RequireMemoryLimits() {
  val unlimited =
      root.apps
          .flatMap { it.objects }
          .flatMap { workload ->
            val podSpec = podSpecs[workload.kind]?.let { manifestTree(workload).at(it) }
            podSpec?.containers().orEmpty().filterNot(::hasMemoryLimit).map {
              "${workload.metadata.name}/${it.path("name").asString()}"
            }
          }
  check(unlimited.isEmpty()) { "Containers without Memory(typical, max): $unlimited" }
}

private fun JsonNode.containers() = path("containers") + path("initContainers")

private fun hasMemoryLimit(container: JsonNode) =
    listOf("requests", "limits").all { container.at("/resources/$it").has("memory") }
