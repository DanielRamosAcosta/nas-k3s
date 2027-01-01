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
import io.fabric8.kubernetes.api.model.apps.DeploymentBuilder
import io.fabric8.kubernetes.api.model.apps.DeploymentSpecBuilder
import io.fabric8.kubernetes.api.model.apps.DeploymentStrategyBuilder
import io.fabric8.kubernetes.api.model.apps.StatefulSetBuilder
import io.fabric8.kubernetes.api.model.apps.StatefulSetSpecBuilder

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

context(scope: AppScope)
fun Deployment(purpose: String? = null, content: DeploymentScope.() -> Unit): Workload {
  val defaults = scope.defaultsFor(WorkloadKind.DEPLOYMENT, workloadName(purpose))
  val deployment = DeploymentScope(scope, defaults).apply(content)
  val workload = workloadOf(defaults, deployment)
  scope.pods += deployment.networked()

  scope.add(
      DeploymentBuilder()
          .withMetadata(objectMeta(workload.name))
          .withSpec(
              DeploymentSpecBuilder()
                  .withReplicas(deployment.replicas)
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
  var replicas: Int? = 1
  var governedByItsService = false
}

context(scope: AppScope)
fun StatefulSet(purpose: String? = null, content: StatefulSetScope.() -> Unit): Workload {
  val defaults = scope.defaultsFor(WorkloadKind.STATEFUL_SET, workloadName(purpose))
  val pod = StatefulSetScope(scope, defaults).apply(content)
  val workload = workloadOf(defaults, pod)
  scope.pods += pod.networked()

  scope.add(
      StatefulSetBuilder()
          .withMetadata(objectMeta(workload.name))
          .withSpec(
              StatefulSetSpecBuilder()
                  .withServiceName(if (pod.governedByItsService) workload.name else null)
                  .withReplicas(pod.replicas)
                  .withSelector(selectorOf(workload))
                  .withTemplate(pod.buildTemplate(workload.selector))
                  .build()
          )
          .build()
  )
  return workload
}

context(scope: AppScope)
fun DaemonSet(purpose: String? = null, content: PodScope.() -> Unit): Workload {
  val defaults = scope.defaultsFor(WorkloadKind.DAEMON_SET, workloadName(purpose))
  val pod = PodScope(scope, defaults, defaults.name).apply(content)
  val workload = workloadOf(defaults, pod)
  scope.pods += pod.networked()

  scope.add(
      DaemonSetBuilder()
          .withMetadata(objectMeta(workload.name))
          .withSpec(
              DaemonSetSpecBuilder()
                  .withSelector(selectorOf(workload))
                  .withTemplate(pod.buildTemplate(workload.selector))
                  .build()
          )
          .build()
  )
  return workload
}

private fun selectorOf(workload: Workload) =
    LabelSelectorBuilder().addToMatchLabels(workload.selector).build()

private fun workloadOf(defaults: WorkloadDefaults, pod: PodScope) =
    Workload(defaults.name, defaults.selector, pod.containers)

context(scope: AppScope)
internal fun workloadName(purpose: String?) = purpose?.let { "${scope.name}-$it" } ?: scope.name
