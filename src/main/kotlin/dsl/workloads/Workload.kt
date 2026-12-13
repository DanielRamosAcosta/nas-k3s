package dsl.workloads

import dsl.AppScope
import dsl.K8sDsl
import dsl.WorkloadDefaults
import dsl.WorkloadKind
import dsl.defaultsFor
import dsl.objectMeta
import dsl.pod.ContainerScope
import dsl.pod.PodScope
import io.fabric8.kubernetes.api.model.LabelSelectorBuilder
import io.fabric8.kubernetes.api.model.apps.DaemonSetBuilder
import io.fabric8.kubernetes.api.model.apps.DaemonSetSpecBuilder
import io.fabric8.kubernetes.api.model.apps.DaemonSetUpdateStrategyBuilder
import io.fabric8.kubernetes.api.model.apps.DeploymentBuilder
import io.fabric8.kubernetes.api.model.apps.DeploymentSpecBuilder
import io.fabric8.kubernetes.api.model.apps.DeploymentStrategyBuilder
import io.fabric8.kubernetes.api.model.apps.StatefulSetBuilder
import io.fabric8.kubernetes.api.model.apps.StatefulSetSpecBuilder
import io.fabric8.kubernetes.api.model.apps.StatefulSetUpdateStrategyBuilder

/** A long-running workload: what a Service needs to select and expose it. */
class Workload
internal constructor(
    val name: String,
    val selector: Map<String, String>,
    internal val containers: List<ContainerScope>,
)

enum class DeploymentStrategy(internal val value: String) {
  RECREATE("Recreate"),
}

@K8sDsl
class DeploymentScope internal constructor(app: AppScope, defaults: WorkloadDefaults) :
    PodScope(app, defaults, defaults.name) {
  var replicas = 1
  var strategy: DeploymentStrategy? = null
}

/** Named after the app, or `<app>-<purpose>`. */
context(scope: AppScope)
fun Deployment(purpose: String? = null, content: DeploymentScope.() -> Unit): Workload {
  val defaults = scope.defaultsFor(WorkloadKind.DEPLOYMENT, workloadName(purpose))
  val deployment = DeploymentScope(scope, defaults).apply(content)
  val workload = workloadOf(defaults, deployment)

  scope.add(
      DeploymentBuilder()
          .withMetadata(objectMeta(workload.name))
          .withSpec(
              DeploymentSpecBuilder()
                  .withReplicas(deployment.replicas)
                  .withMinReadySeconds(defaults.minReadySeconds)
                  .withRevisionHistoryLimit(defaults.revisionHistoryLimit)
                  .withStrategy(
                      deployment.strategy?.let {
                        DeploymentStrategyBuilder().withType(it.value).build()
                      }
                  )
                  .withSelector(selectorOf(workload))
                  .withTemplate(deployment.buildTemplate(workload.selector))
                  .build()
          )
          .build()
  )
  return workload
}

@K8sDsl
class StatefulSetScope internal constructor(app: AppScope, defaults: WorkloadDefaults) :
    PodScope(app, defaults, defaults.name) {
  /** Null when something else scales it, so that the sync does not fight it. */
  var replicas: Int? = 1
  /** The Service exposing the set gives its pods their network identity. */
  var governedByItsService = false
}

/** Named after the app, or `<app>-<purpose>`. */
context(scope: AppScope)
fun StatefulSet(purpose: String? = null, content: StatefulSetScope.() -> Unit): Workload {
  val defaults = scope.defaultsFor(WorkloadKind.STATEFUL_SET, workloadName(purpose))
  val pod = StatefulSetScope(scope, defaults).apply(content)
  val workload = workloadOf(defaults, pod)

  scope.add(
      StatefulSetBuilder()
          .withMetadata(objectMeta(workload.name))
          .withSpec(
              StatefulSetSpecBuilder()
                  .withServiceName(if (pod.governedByItsService) workload.name else null)
                  .withReplicas(pod.replicas)
                  .withSelector(selectorOf(workload))
                  .withTemplate(pod.buildTemplate(workload.selector))
                  .withUpdateStrategy(
                      if (defaults.explicitRollingUpdate)
                          StatefulSetUpdateStrategyBuilder().withType("RollingUpdate").build()
                      else null
                  )
                  .build()
          )
          .build()
  )
  return workload
}

/** One pod per node. Named after the app, or `<app>-<purpose>`. */
context(scope: AppScope)
fun DaemonSet(purpose: String? = null, content: PodScope.() -> Unit): Workload {
  val defaults = scope.defaultsFor(WorkloadKind.DAEMON_SET, workloadName(purpose))
  val pod = PodScope(scope, defaults, defaults.name).apply(content)
  val workload = workloadOf(defaults, pod)

  scope.add(
      DaemonSetBuilder()
          .withMetadata(objectMeta(workload.name))
          .withSpec(
              DaemonSetSpecBuilder()
                  .withMinReadySeconds(defaults.minReadySeconds)
                  .withSelector(selectorOf(workload))
                  .withTemplate(pod.buildTemplate(workload.selector))
                  .withUpdateStrategy(
                      if (defaults.explicitRollingUpdate)
                          DaemonSetUpdateStrategyBuilder().withType("RollingUpdate").build()
                      else null
                  )
                  .build()
          )
          .build()
  )
  return workload
}

private fun selectorOf(workload: Workload) =
    LabelSelectorBuilder().addToMatchLabels(workload.selector).build()

private fun workloadOf(defaults: WorkloadDefaults, pod: PodScope) =
    Workload(defaults.name, mapOf(defaults.selectorLabel to defaults.name), pod.containers)

context(scope: AppScope)
internal fun workloadName(purpose: String?) = purpose?.let { "${scope.name}-$it" } ?: scope.name
