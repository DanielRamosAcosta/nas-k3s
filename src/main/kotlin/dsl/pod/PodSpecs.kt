package dsl.pod

import dsl.RootScope
import dsl.manifestTree
import tools.jackson.databind.JsonNode

private val podTemplate = listOf("spec", "template")

private val podTemplatePaths =
    mapOf(
        "Deployment" to podTemplate,
        "StatefulSet" to podTemplate,
        "DaemonSet" to podTemplate,
        "Job" to podTemplate,
        "CronJob" to listOf("spec", "jobTemplate") + podTemplate,
    )

internal fun podTemplatePath(kind: String): List<String>? = podTemplatePaths[kind]

internal fun RootScope.podSpecs(): List<Pair<String, JsonNode>> =
    apps
        .flatMap { it.objects }
        .mapNotNull { workload ->
          podTemplatePath(workload.kind)?.let { path ->
            workload.metadata.name to manifestTree(workload).at("/${path.joinToString("/")}/spec")
          }
        }
