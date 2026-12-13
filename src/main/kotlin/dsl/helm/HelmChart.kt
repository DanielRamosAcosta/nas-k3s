package dsl.helm

import dsl.AppScope
import dsl.K8sDsl
import dsl.WorkloadKind
import dsl.defaultsFor
import dsl.networking.ServiceRef
import org.cdk8s.ApiObject
import org.cdk8s.Helm
import org.cdk8s.HelmProps
import org.cdk8s.JsonPatch

private val workloadKinds =
    mapOf(
        "Deployment" to WorkloadKind.DEPLOYMENT,
        "StatefulSet" to WorkloadKind.STATEFUL_SET,
        "DaemonSet" to WorkloadKind.DAEMON_SET,
    )

/** Kinds that live outside any namespace, which the chart's namespace must not reach. */
private val clusterScopedKinds =
    setOf(
        "APIService",
        "ClusterRole",
        "ClusterRoleBinding",
        "CustomResourceDefinition",
        "IngressClass",
        "MutatingWebhookConfiguration",
        "Namespace",
        "PersistentVolume",
        "PriorityClass",
        "StorageClass",
        "ValidatingWebhookConfiguration",
    )

@K8sDsl
class HelmChartScope internal constructor(private val scope: AppScope, private val helm: Helm) {
  /** A Service the chart renders, for the apps that talk to it. */
  fun Service(name: String, port: Int): ServiceRef {
    find("Service", name)
    return ServiceRef(name, port, scope.namespace)
  }

  /** Adds [annotations] to a resource the chart renders. */
  fun Annotate(kind: String, name: String, annotations: Map<String, String>) {
    val metadata = find(kind, name).metadata
    annotations.forEach { (key, value) -> metadata.addAnnotation(key, value) }
  }

  /** Leaves out a resource the chart renders but the app does not want. */
  fun Without(kind: String, name: String) {
    helm.node.tryRemoveChild(find(kind, name).node.id)
  }

  private fun find(kind: String, name: String): ApiObject =
      checkNotNull(helm.apiObjects.singleOrNull { it.kind == kind && it.name == name }) {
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
  val helm =
      Helm(
          scope.chart,
          "helm-$chart",
          HelmProps.builder()
              .repo(repo)
              .chart(chart)
              .version(version)
              .releaseName(scope.name)
              .namespace(scope.namespace)
              .values(values)
              .helmFlags(listOf("--skip-tests", "--include-crds"))
              .build(),
      )
  helm.apiObjects.forEach { obj ->
    scope.chart.labels.forEach { (key, value) -> obj.metadata.addLabel(key, value) }
    obj.addPolicyPodAnnotations()
    if (obj.kind in clusterScopedKinds) obj.addJsonPatch(JsonPatch.remove("/metadata/namespace"))
  }
  return HelmChartScope(scope, helm).content()
}

context(scope: AppScope)
@Suppress("UNCHECKED_CAST")
private fun ApiObject.addPolicyPodAnnotations() {
  val kind = workloadKinds[kind] ?: return
  val annotations = scope.defaultsFor(kind, name).podAnnotations
  if (annotations.isEmpty()) return
  val template = (toJson() as Map<String, Any?>)["spec"].let { it as Map<String, Any?> }["template"]
  val existing =
      ((template as Map<String, Any?>)["metadata"] as? Map<String, Any?>)?.get("annotations")
          as? Map<String, String> ?: emptyMap()
  addJsonPatch(JsonPatch.add("/spec/template/metadata/annotations", existing + annotations))
}
