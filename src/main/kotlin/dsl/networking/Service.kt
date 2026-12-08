package dsl.networking

import dsl.AppScope
import dsl.workloads.Workload
import imports.k8s.IntOrString
import imports.k8s.KubeService
import imports.k8s.KubeServiceProps
import imports.k8s.ObjectMeta
import imports.k8s.ServicePort
import imports.k8s.ServiceSpec

class ServiceRef internal constructor(val name: String, val port: Int, namespace: String) {
  val host = "$name.$namespace.svc.cluster.local"

  fun clusterUrl(scheme: String = "http") = "$scheme://$host:$port"
}

object Service {
  /** A Service exposing every port of the [workload]'s containers, as `<container>-<port>`. */
  context(scope: AppScope)
  fun exposing(workload: Workload): ServiceRef = expose(workload)
}

context(scope: AppScope)
private fun expose(workload: Workload): ServiceRef {
  val ports =
      workload.containers.flatMap { container ->
        container.ports.map {
          ServicePort.builder()
              .name("${container.name}-${it.name}")
              .port(it.number)
              .targetPort(IntOrString.fromNumber(it.number))
              .protocol(if (it.udp) "UDP" else null)
              .build()
        }
      }
  val annotations =
      workload.containers.fold(emptyMap<String, String>()) { all, container ->
        val clash = all.keys intersect container.serviceAnnotations.keys
        check(clash.isEmpty()) { "Workload '${workload.name}' sets $clash twice on its Service" }
        all + container.serviceAnnotations
      }

  KubeService(
      scope.chart,
      "service-${workload.name}",
      KubeServiceProps.builder()
          .metadata(
              ObjectMeta.builder()
                  .name(workload.name)
                  .labels(workload.selector)
                  .annotations(annotations.ifEmpty { null })
                  .build()
          )
          .spec(ServiceSpec.builder().selector(workload.selector).ports(ports).build())
          .build(),
  )
  return ServiceRef(workload.name, ports.first().port.toInt(), scope.namespace)
}
