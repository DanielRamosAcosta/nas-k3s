package dsl.helm

import dsl.AppScope
import dsl.K8sDsl
import dsl.WorkloadKind
import dsl.config.toCompactJson
import dsl.defaultsFor
import dsl.networking.ServiceRef
import io.fabric8.kubernetes.api.model.GenericKubernetesResource
import org.yaml.snakeyaml.DumperOptions
import org.yaml.snakeyaml.LoaderOptions
import org.yaml.snakeyaml.Yaml
import org.yaml.snakeyaml.constructor.SafeConstructor
import org.yaml.snakeyaml.nodes.Tag
import org.yaml.snakeyaml.representer.Representer
import org.yaml.snakeyaml.resolver.Resolver
import tools.jackson.databind.json.JsonMapper

/**
 * Kubernetes reads manifests as YAML 1.1, where `yes` and `on` are booleans and `0644` is octal, so
 * the chart's output is read the same way, not as Jackson's YAML 1.2. Timestamps stay strings, as
 * they reach the API server.
 */
private object KubernetesYamlResolver : Resolver() {
  override fun addImplicitResolvers() {
    addImplicitResolver(Tag.BOOL, BOOL, "yYnNtTfFoO")
    addImplicitResolver(Tag.INT, INT, "-+0123456789")
    addImplicitResolver(Tag.FLOAT, FLOAT, "-+0123456789.")
    addImplicitResolver(Tag.MERGE, MERGE, "<")
    addImplicitResolver(Tag.NULL, NULL, "~nN\u0000")
    addImplicitResolver(Tag.NULL, EMPTY, null)
  }
}

/** The CRDs of some charts (Traefik's) are larger than SnakeYAML's default 3 MB. */
private val helmOutputLimits = LoaderOptions().apply { codePointLimit = 64 * 1024 * 1024 }

private val helmOutputMapper = JsonMapper()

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
  /** Checks the chart renders the Service [service] declares, which other apps talk to. */
  fun Renders(service: ServiceRef) {
    check(service.namespace == scope.namespace) {
      "Service '${service.name}' is declared in '${service.namespace}', not in '${scope.namespace}'"
    }
    find("Service", service.name)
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

/** Chart [name] at [version] of the Helm repository [repo], like an image with its tag. */
data class Chart(val repo: String, val name: String, val version: String)

/**
 * The manifests of [chart], rendered with [values] by `helm template` (with its CRDs, without its
 * test pods), released as the app. The chart owns the shape of its workloads; of the render's
 * policies, they only get the pod annotations.
 */
context(scope: AppScope)
fun <T> HelmChart(
    chart: Chart,
    values: Map<String, Any> = emptyMap(),
    content: HelmChartScope.() -> T,
): T {
  val rendered = helmTemplate(chart, values)
  rendered.forEach { obj ->
    obj.addPolicyPodAnnotations()
    scope.add(obj)
  }
  return HelmChartScope(scope, rendered).content()
}

context(scope: AppScope)
private fun helmTemplate(chart: Chart, values: Map<String, Any>): List<GenericKubernetesResource> {
  val process =
      ProcessBuilder(
              "helm",
              "template",
              scope.name,
              chart.name,
              "--repo",
              chart.repo,
              "--version",
              chart.version,
              "--namespace",
              scope.namespace,
              "--values",
              "-",
              "--skip-tests",
              "--include-crds",
          )
          .redirectError(ProcessBuilder.Redirect.INHERIT)
          .start()
  // JSON is YAML too, and leaves no string for Helm's YAML 1.1 parser to read as a boolean.
  process.outputStream.bufferedWriter().use { it.write(values.toCompactJson()) }
  val output = process.inputStream.bufferedReader().readText()
  check(process.waitFor() == 0) {
    "helm template of chart '${chart.name}' for '${scope.name}' failed"
  }
  val yaml =
      Yaml(
          SafeConstructor(helmOutputLimits),
          Representer(DumperOptions()),
          DumperOptions(),
          helmOutputLimits,
          KubernetesYamlResolver,
      )
  // Templates that render nothing still leave their empty document behind.
  return yaml.loadAll(output).filterIsInstance<Map<*, *>>().map {
    helmOutputMapper.convertValue(it, GenericKubernetesResource::class.java)
  }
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
