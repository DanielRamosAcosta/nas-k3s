package dsl

import imports.k8s.DeploymentSpec
import imports.k8s.KubeDeployment
import imports.k8s.KubeDeploymentProps
import imports.k8s.LabelSelector
import imports.k8s.ObjectMeta
import imports.k8s.PodSpec
import imports.k8s.PodTemplateSpec

class Workload
internal constructor(
    val name: String,
    val selector: Map<String, String>,
    internal val containers: List<ContainerScope>,
)

@K8sDsl
class DeploymentScope internal constructor() {
  var replicas = 1
  internal val containers = mutableListOf<ContainerScope>()

  fun Container(name: String, image: String, content: ContainerScope.() -> Unit = {}) {
    containers += ContainerScope(name, image).apply(content)
  }
}

context(scope: AppScope)
fun Deployment(name: String, content: DeploymentScope.() -> Unit): Workload {
  val deployment = DeploymentScope().apply(content)
  val selector = mapOf("name" to name)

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
                  .selector(LabelSelector.builder().matchLabels(selector).build())
                  .template(
                      PodTemplateSpec.builder()
                          .metadata(
                              ObjectMeta.builder()
                                  .labels(selector)
                                  .annotations(mapOf("reloader.stakater.com/auto" to "true"))
                                  .build()
                          )
                          .spec(
                              PodSpec.builder()
                                  .containers(deployment.containers.map { it.build() })
                                  .build()
                          )
                          .build()
                  )
                  .build()
          )
          .build(),
  )

  return Workload(name, selector, deployment.containers)
}
