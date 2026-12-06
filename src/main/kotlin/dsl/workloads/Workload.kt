package dsl.workloads

import dsl.AppScope
import dsl.K8sDsl
import dsl.pod.ContainerScope
import dsl.pod.PodScope
import imports.k8s.DaemonSetSpec
import imports.k8s.DaemonSetUpdateStrategy
import imports.k8s.DeploymentSpec
import imports.k8s.DeploymentStrategy as K8sDeploymentStrategy
import imports.k8s.KubeDaemonSet
import imports.k8s.KubeDaemonSetProps
import imports.k8s.KubeDeployment
import imports.k8s.KubeDeploymentProps
import imports.k8s.KubeStatefulSet
import imports.k8s.KubeStatefulSetProps
import imports.k8s.LabelSelector
import imports.k8s.ObjectMeta
import imports.k8s.StatefulSetSpec
import imports.k8s.StatefulSetUpdateStrategy
import org.cdk8s.JsonPatch

class Workload
internal constructor(
    val name: String,
    internal val containers: List<ContainerScope>,
) {
  val selector = mapOf("name" to name)
}

private val reloaderAnnotation = mapOf("reloader.stakater.com/auto" to "true")

enum class DeploymentStrategy(internal val value: String) {
  RECREATE("Recreate"),
}

@K8sDsl
class DeploymentScope internal constructor(app: AppScope, name: String) :
    PodScope(app, name, name) {
  var replicas = 1
  var strategy: DeploymentStrategy? = null
}

context(scope: AppScope)
fun Deployment(purpose: String? = null, content: DeploymentScope.() -> Unit): Workload {
  val name = workloadName(purpose)
  val deployment = DeploymentScope(scope, name).apply(content)
  val workload = Workload(name, deployment.containers)

  KubeDeployment(
      scope.chart,
      "deployment-$name",
      KubeDeploymentProps.builder()
          .metadata(ObjectMeta.builder().name(name).build())
          .spec(
              DeploymentSpec.builder()
                  .replicas(deployment.replicas)
                  .minReadySeconds(10)
                  .revisionHistoryLimit(10)
                  .strategy(
                      deployment.strategy?.let {
                        K8sDeploymentStrategy.builder().type(it.value).build()
                      }
                  )
                  .selector(LabelSelector.builder().matchLabels(workload.selector).build())
                  .template(deployment.buildTemplate(workload.selector, reloaderAnnotation))
                  .build()
          )
          .build(),
  )
  return workload
}

context(scope: AppScope)
fun StatefulSet(purpose: String? = null, content: PodScope.() -> Unit): Workload {
  val name = workloadName(purpose)
  val pod = PodScope(scope, name, name).apply(content)
  val workload = Workload(name, pod.containers)

  KubeStatefulSet(
          scope.chart,
          "statefulset-$name",
          KubeStatefulSetProps.builder()
              .metadata(ObjectMeta.builder().name(name).build())
              .spec(
                  StatefulSetSpec.builder()
                      .serviceName(name)
                      .replicas(1)
                      .selector(LabelSelector.builder().matchLabels(workload.selector).build())
                      .template(pod.buildTemplate(workload.selector, reloaderAnnotation))
                      .updateStrategy(
                          StatefulSetUpdateStrategy.builder().type("RollingUpdate").build()
                      )
                      .build()
              )
              .build(),
      )
      // The imported schema marks serviceName as required, but the API server accepts it unset
      // and our StatefulSets never had one.
      .addJsonPatch(JsonPatch.remove("/spec/serviceName"))
  return workload
}

context(scope: AppScope)
fun DaemonSet(purpose: String? = null, content: PodScope.() -> Unit): Workload {
  val name = workloadName(purpose)
  val pod = PodScope(scope, name, name).apply(content)
  val workload = Workload(name, pod.containers)

  KubeDaemonSet(
      scope.chart,
      "daemonset-$name",
      KubeDaemonSetProps.builder()
          .metadata(ObjectMeta.builder().name(name).build())
          .spec(
              DaemonSetSpec.builder()
                  .minReadySeconds(10)
                  .selector(LabelSelector.builder().matchLabels(workload.selector).build())
                  .template(pod.buildTemplate(workload.selector, reloaderAnnotation))
                  .updateStrategy(DaemonSetUpdateStrategy.builder().type("RollingUpdate").build())
                  .build()
          )
          .build(),
  )
  return workload
}

context(scope: AppScope)
private fun workloadName(purpose: String?) = purpose?.let { "${scope.name}-$it" } ?: scope.name
