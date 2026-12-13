package dsl.helm

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.dataformat.yaml.YAMLMapper
import dsl.AppScope
import dsl.K8sDsl
import dsl.WorkloadKind
import dsl.defaultsFor
import dsl.networking.ServiceRef
import io.fabric8.kubernetes.api.model.GenericKubernetesResource
import java.io.File

private val helmOutput = YAMLMapper()

private val workloadKinds =
    mapOf(
        "Deployment" to WorkloadKind.DEPLOYMENT,
        "StatefulSet" to WorkloadKind.STATEFUL_SET,
        "DaemonSet" to WorkloadKind.DAEMON_SET,
    )

@K8sDsl
class HelmChartScope
internal constructor(
    private val scope: AppScope,
    private val rendered: List<GenericKubernetesResource>,
) {
  /** A Service the chart renders, for the apps that talk to it. */
  fun Service(name: String, port: Int): ServiceRef {
    find("Service", name)
    return ServiceRef(name, port, scope.namespace)
  }

  /** Adds [annotations] to a resource the chart renders. */
  fun Annotate(kind: String, name: String, annotations: Map<String, String>) {
    val metadata = find(kind, name).metadata
    metadata.annotations = metadata.annotations.orEmpty() + annotations
  }

  /** Leaves out a resource the chart renders but the app does not want. */
  fun Without(kind: String, name: String) {
    scope.objects.remove(find(kind, name))
  }

  private fun find(kind: String, name: String): GenericKubernetesResource =
      checkNotNull(rendered.singleOrNull { it.kind == kind && it.metadata.name == name }) {
        "Chart of '${scope.name}' renders no $kind '$name'"
      }
}

/**
 * The manifests of [chart] at [version] from the Helm repository [repo], rendered with [values] by
 * `helm template` (with its CRDs, without its test pods), released as the app. The chart owns the
 * shape of its workloads; of the render's policies, they only get the pod annotations.
 */
context(scope: AppScope)
fun <T> HelmChart(
    repo: String,
    chart: String,
    version: String,
    values: Map<String, Any> = emptyMap(),
    content: HelmChartScope.() -> T,
): T {
  val rendered = helmTemplate(repo, chart, version, values)
  rendered.forEach { obj ->
    obj.metadata.labels = obj.metadata.labels.orEmpty() + scope.labels
    obj.addPolicyPodAnnotations()
    scope.add(obj)
  }
  return HelmChartScope(scope, rendered).content()
}

context(scope: AppScope)
private fun helmTemplate(
    repo: String,
    chart: String,
    version: String,
    values: Map<String, Any>,
): List<GenericKubernetesResource> {
  // JSON is YAML too, and leaves no string for Helm's YAML 1.1 parser to read as a boolean.
  val valuesFile = File.createTempFile("$chart-values", ".json").apply { deleteOnExit() }
  ObjectMapper().writeValue(valuesFile, values)
  val process =
      ProcessBuilder(
              "helm",
              "template",
              scope.name,
              chart,
              "--repo",
              repo,
              "--version",
              version,
              "--namespace",
              scope.namespace,
              "--values",
              valuesFile.path,
              "--skip-tests",
              "--include-crds",
          )
          .redirectError(ProcessBuilder.Redirect.INHERIT)
          .start()
  val output = process.inputStream.bufferedReader().readText()
  check(process.waitFor() == 0) { "helm template of chart '$chart' for '${scope.name}' failed" }
  // Templates that render nothing still leave their empty document behind.
  return helmOutput
      .readerFor(JsonNode::class.java)
      .readValues<JsonNode?>(output)
      .readAll()
      .filter { it?.isObject == true }
      .map { helmOutput.treeToValue(it, GenericKubernetesResource::class.java) }
}

context(scope: AppScope)
@Suppress("UNCHECKED_CAST")
private fun GenericKubernetesResource.addPolicyPodAnnotations() {
  val kind = workloadKinds[kind] ?: return
  val annotations = scope.defaultsFor(kind, metadata.name).podAnnotations
  if (annotations.isEmpty()) return
  val template = (additionalProperties["spec"] as Map<String, Any?>)["template"]
  val metadata = (template as MutableMap<String, Any?>)["metadata"] as MutableMap<String, Any?>
  metadata["annotations"] =
      (metadata["annotations"] as? Map<String, String>).orEmpty() + annotations
}
