package dsl.workloads

import dsl.AppScope
import dsl.K8sDsl
import dsl.WorkloadDefaults
import dsl.WorkloadKind
import dsl.defaultsFor
import dsl.pod.ContainerScope
import dsl.pod.PodScope
import org.cdk8s.JsonPatch
import org.cdk8s.plus33.k8s.DaemonSetSpec
import org.cdk8s.plus33.k8s.DaemonSetUpdateStrategy
import org.cdk8s.plus33.k8s.DeploymentSpec
import org.cdk8s.plus33.k8s.DeploymentStrategy as K8sDeploymentStrategy
import org.cdk8s.plus33.k8s.KubeDaemonSet
import org.cdk8s.plus33.k8s.KubeDaemonSetProps
import org.cdk8s.plus33.k8s.KubeDeployment
import org.cdk8s.plus33.k8s.KubeDeploymentProps
import org.cdk8s.plus33.k8s.KubeStatefulSet
import org.cdk8s.plus33.k8s.KubeStatefulSetProps
import org.cdk8s.plus33.k8s.LabelSelector
import org.cdk8s.plus33.k8s.ObjectMeta
import org.cdk8s.plus33.k8s.StatefulSetSpec
import org.cdk8s.plus33.k8s.StatefulSetUpdateStrategy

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

  KubeDeployment(
      scope.chart,
      "deployment-${workload.name}",
      KubeDeploymentProps.builder()
          .metadata(ObjectMeta.builder().name(workload.name).build())
          .spec(
              DeploymentSpec.builder()
                  .replicas(deployment.replicas)
                  .minReadySeconds(defaults.minReadySeconds)
                  .revisionHistoryLimit(defaults.revisionHistoryLimit)
                  .strategy(
                      deployment.strategy?.let {
                        K8sDeploymentStrategy.builder().type(it.value).build()
                      }
                  )
                  .selector(LabelSelector.builder().matchLabels(workload.selector).build())
                  .template(deployment.buildTemplate(workload.selector))
                  .build()
          )
          .build(),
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

  val statefulSet =
      KubeStatefulSet(
          scope.chart,
          "statefulset-${workload.name}",
          KubeStatefulSetProps.builder()
              .metadata(ObjectMeta.builder().name(workload.name).build())
              .spec(
                  StatefulSetSpec.builder()
                      .serviceName(workload.name)
                      .replicas(pod.replicas)
                      .selector(LabelSelector.builder().matchLabels(workload.selector).build())
                      .template(pod.buildTemplate(workload.selector))
                      .updateStrategy(
                          if (defaults.explicitRollingUpdate)
                              StatefulSetUpdateStrategy.builder().type("RollingUpdate").build()
                          else null
                      )
                      .build()
              )
              .build(),
      )
  // The imported schema marks serviceName as required, but the API server accepts it unset.
  if (!pod.governedByItsService) statefulSet.addJsonPatch(JsonPatch.remove("/spec/serviceName"))
  return workload
}

/** One pod per node. Named after the app, or `<app>-<purpose>`. */
context(scope: AppScope)
fun DaemonSet(purpose: String? = null, content: PodScope.() -> Unit): Workload {
  val defaults = scope.defaultsFor(WorkloadKind.DAEMON_SET, workloadName(purpose))
  val pod = PodScope(scope, defaults, defaults.name).apply(content)
  val workload = workloadOf(defaults, pod)

  KubeDaemonSet(
      scope.chart,
      "daemonset-${workload.name}",
      KubeDaemonSetProps.builder()
          .metadata(ObjectMeta.builder().name(workload.name).build())
          .spec(
              DaemonSetSpec.builder()
                  .minReadySeconds(defaults.minReadySeconds)
                  .selector(LabelSelector.builder().matchLabels(workload.selector).build())
                  .template(pod.buildTemplate(workload.selector))
                  .updateStrategy(
                      if (defaults.explicitRollingUpdate)
                          DaemonSetUpdateStrategy.builder().type("RollingUpdate").build()
                      else null
                  )
                  .build()
          )
          .build(),
  )
  return workload
}

private fun workloadOf(defaults: WorkloadDefaults, pod: PodScope) =
    Workload(defaults.name, mapOf(defaults.selectorLabel to defaults.name), pod.containers)

context(scope: AppScope)
internal fun workloadName(purpose: String?) = purpose?.let { "${scope.name}-$it" } ?: scope.name
