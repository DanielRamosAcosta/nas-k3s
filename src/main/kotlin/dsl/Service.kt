package dsl

import imports.k8s.IntOrString
import imports.k8s.KubeService
import imports.k8s.KubeServiceProps
import imports.k8s.ObjectMeta
import imports.k8s.ServicePort
import imports.k8s.ServiceSpec

class ServiceRef internal constructor(val name: String, val port: Int)

context(scope: AppScope)
fun ServiceFor(workload: Workload): ServiceRef {
  val ports =
      workload.containers.flatMap { container ->
        container.ports.map {
          ServicePort.builder()
              .name("${container.name}-${it.name}")
              .port(it.number)
              .targetPort(IntOrString.fromNumber(it.number))
              .build()
        }
      }

  KubeService(
      scope.chart,
      "service-${workload.name}",
      KubeServiceProps.builder()
          .metadata(ObjectMeta.builder().name(workload.name).labels(workload.selector).build())
          .spec(ServiceSpec.builder().selector(workload.selector).ports(ports).build())
          .build(),
  )
  return ServiceRef(workload.name, ports.first().port.toInt())
}
