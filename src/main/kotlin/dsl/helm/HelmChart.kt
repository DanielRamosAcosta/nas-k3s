package dsl.helm

import dsl.AppScope
import dsl.K8sDsl
import dsl.WorkloadKind
import dsl.config.toCompactJson
import dsl.contentHash
import dsl.defaultsFor
import dsl.networking.ApiServer
import dsl.networking.NetworkedPod
import dsl.networking.PodNetwork
import dsl.networking.PodSelector
import dsl.networking.Reaches
import dsl.networking.ServiceRef
import dsl.prometheus.scrapedPort
import io.fabric8.kubernetes.api.model.GenericKubernetesResource
import io.fabric8.kubernetes.api.model.IntOrString
import io.fabric8.kubernetes.api.model.Quantity
import io.fabric8.kubernetes.api.model.Service
import io.fabric8.kubernetes.api.model.ServiceBuilder
import io.fabric8.kubernetes.api.model.ServicePort
import io.fabric8.kubernetes.api.model.ServicePortBuilder
import org.yaml.snakeyaml.DumperOptions
import org.yaml.snakeyaml.LoaderOptions
import org.yaml.snakeyaml.Yaml
import org.yaml.snakeyaml.constructor.SafeConstructor
import org.yaml.snakeyaml.nodes.Tag
import org.yaml.snakeyaml.representer.Representer
import org.yaml.snakeyaml.resolver.Resolver
import tools.jackson.databind.json.JsonMapper

/**
 * YAML 1.1, as Kubernetes reads the chart's output: Jackson's YAML 1.2 takes `yes` and `0644` for
 * something else.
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

private val jobKinds = mapOf("Job" to WorkloadKind.JOB, "CronJob" to WorkloadKind.CRON_JOB)

@K8sDsl
class HelmChartScope
internal constructor(
    private val scope: AppScope,
    private val rendered: List<GenericKubernetesResource>,
) {
  private val workloads = rendered.filter { it.kind in workloadKinds }

  private val networks = workloads.associate { workload ->
    workload.metadata.name to PodNetwork().apply { if (workload.mountsToken()) Reaches(ApiServer) }
  }

  fun PodsOf(workload: String, content: PodNetwork.() -> Unit) {
    checkNotNull(networks[workload]) {
          "Chart of '${scope.name}' renders no workload '$workload'"
        }
        .content()
  }

  fun Renders(service: ServiceRef) {
    check(service.namespace == scope.namespace) {
      "Service '${service.name}' is declared in '${service.namespace}', not in '${scope.namespace}'"
    }
    find("Service", service.name)
  }

  fun Annotate(kind: String, name: String, annotations: Map<String, String>) {
    val metadata = find(kind, name).metadata
    metadata.annotations = metadata.annotations.orEmpty() + annotations
  }

  /** For every container of the workload whose memory the values of the chart leave open. */
  fun Memory(workload: String, typical: Quantity, max: Quantity) {
    val rendered =
        checkNotNull(workloads.singleOrNull { it.metadata.name == workload }) {
          "Chart of '${scope.name}' renders no workload '$workload'"
        }
    listOf("containers", "initContainers")
        .flatMap { rendered.maps("spec", "template", "spec", it) }
        .filter { it.at("resources", "limits", "memory") == null }
        .forEach { container ->
          (container as MutableMap<String, Any?>)["resources"] =
              mapOf(
                  "requests" to mapOf("memory" to typical.toString()),
                  "limits" to mapOf("memory" to max.toString()),
              )
        }
  }

  fun Without(kind: String, name: String) {
    scope.objects.remove(find(kind, name))
  }

  internal fun networkedPods(): List<NetworkedPod> = workloads.map { workload ->
    val labels = workload.labels()
    val podAnnotations = workload.strings("spec", "template", "metadata", "annotations")
    val serviceAnnotations =
        rendered
            .filter { it.kind == "Service" }
            .filter { labels.entries.containsAll(it.strings("spec", "selector").entries) }
            .map { it.metadata.annotations.orEmpty() }
    NetworkedPod(
        workload.metadata.name,
        PodSelector(scope.namespace, workload.strings("spec", "selector", "matchLabels")),
        networks.getValue(workload.metadata.name),
        (serviceAnnotations + podAnnotations).mapNotNull(::scrapedPort).distinct(),
    )
  }

  internal fun services(): List<Service> =
      rendered
          .filter { it.kind == "Service" }
          .map { service ->
            val selector = service.strings("spec", "selector")
            val namedPorts =
                workloads
                    .filter { it.labels().entries.containsAll(selector.entries) }
                    .flatMap { it.maps("spec", "template", "spec", "containers") }
                    .flatMap { it.maps("ports") }
                    .associate { it["name"] to it["containerPort"] as Int }
            ServiceBuilder()
                .withMetadata(service.metadata)
                .withNewSpec()
                .withSelector<String, String>(selector)
                .withPorts(service.maps("spec", "ports").map { servicePort(it, namedPorts) })
                .endSpec()
                .build()
          }

  private fun servicePort(port: Map<String, Any?>, namedPorts: Map<Any?, Int>): ServicePort {
    val target = port["targetPort"] ?: port["port"]
    return ServicePortBuilder()
        .withPort(port["port"] as Int)
        .withTargetPort(IntOrString(target as? Int ?: namedPorts.getValue(target)))
        .withProtocol(port["protocol"] as String?)
        .build()
  }

  private fun find(kind: String, name: String): GenericKubernetesResource =
      checkNotNull(rendered.singleOrNull { it.kind == kind && it.metadata.name == name }) {
        "Chart of '${scope.name}' renders no $kind '$name'"
      }
}

data class Chart(val repo: String, val name: String, val version: String)

context(scope: AppScope)
fun <T> HelmChart(
    chart: Chart,
    values: Map<String, Any> = emptyMap(),
    content: HelmChartScope.() -> T,
): T {
  val rendered = helmTemplate(chart, values)
  rendered.forEach { obj ->
    obj.addPolicyPodAnnotations()
    obj.addPolicyUserNamespace()
    obj.nameJobByContent()
    scope.add(obj)
  }
  val release = HelmChartScope(scope, rendered)
  val result = release.content()
  scope.pods += release.networkedPods()
  scope.chartServices += release.services()
  return result
}

private fun GenericKubernetesResource.labels() = strings("spec", "template", "metadata", "labels")

private fun GenericKubernetesResource.mountsToken() =
    additionalProperties.at("spec", "template", "spec", "automountServiceAccountToken") != false

@Suppress("UNCHECKED_CAST")
private fun GenericKubernetesResource.strings(vararg path: String) =
    (additionalProperties.at(*path) as? Map<String, Any?>).orEmpty().mapValues {
      it.value.toString()
    }

private fun GenericKubernetesResource.maps(vararg path: String) = additionalProperties.maps(*path)

@Suppress("UNCHECKED_CAST")
private fun Map<String, Any?>.maps(vararg path: String) =
    (at(*path) as? List<Map<String, Any?>>).orEmpty()

private fun Map<String, Any?>.at(vararg path: String) =
    path.fold(this as Any?) { value, key -> (value as? Map<*, *>)?.get(key) }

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

context(scope: AppScope)
@Suppress("UNCHECKED_CAST")
private fun GenericKubernetesResource.addPolicyUserNamespace() {
  val workload = (workloadKinds + jobKinds)[kind] ?: return
  if (!scope.defaultsFor(workload, metadata.name).ownUserNamespace) return
  val job = if (workload == WorkloadKind.CRON_JOB) arrayOf("spec", "jobTemplate") else emptyArray()
  val podSpec = additionalProperties.at(*job, "spec", "template", "spec")
  (podSpec as MutableMap<String, Any?>).putIfAbsent("hostUsers", false)
}

/** A chart may name its Job by its own values, which do not know what the policies add to it. */
private fun GenericKubernetesResource.nameJobByContent() {
  if (kind != "Job") return
  metadata.name += "-${contentHash(additionalProperties)}"
}
