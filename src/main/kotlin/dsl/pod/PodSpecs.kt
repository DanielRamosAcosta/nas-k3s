package dsl.pod

import dsl.manifestTree
import io.fabric8.kubernetes.api.model.HasMetadata
import tools.jackson.databind.JsonNode

private val podSpecs =
    mapOf(
        "Deployment" to "/spec/template/spec",
        "StatefulSet" to "/spec/template/spec",
        "DaemonSet" to "/spec/template/spec",
        "Job" to "/spec/template/spec",
        "CronJob" to "/spec/jobTemplate/spec/template/spec",
    )

internal fun podSpec(workload: HasMetadata): JsonNode? =
    podSpecs[workload.kind]?.let { manifestTree(workload).at(it) }
