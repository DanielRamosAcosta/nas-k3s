package dsl.networking

import dsl.AppScope
import dsl.workloads.Workload
import dsl.workloads.workloadName
import org.cdk8s.plus33.k8s.IntOrString
import org.cdk8s.plus33.k8s.KubeService
import org.cdk8s.plus33.k8s.KubeServiceProps
import org.cdk8s.plus33.k8s.ObjectMeta
import org.cdk8s.plus33.k8s.ServicePort
import org.cdk8s.plus33.k8s.ServiceSpec

class ServiceRef internal constructor(val name: String, val port: Int, val namespace: String) {
  val host = "$name.$namespace.svc.cluster.local"

  fun clusterUrl(scheme: String = "http") = "$scheme://$host:$port"
}

/** How the Service names its ports. */
enum class PortNaming {
  /** `<container>-<port>`: unique even when several containers name a port alike. */
  CONTAINER_AND_PORT,
  /** The port's own name, for clients that look a port up by name. */
  PORT,
}

/** `LoadBalancer` publishes the Service on the node's own ports, through k3s's ServiceLB. */
enum class ServiceType(internal val value: String?) {
  CLUSTER_IP(null),
  LOAD_BALANCER("LoadBalancer"),
}

object Service {
  /** A Service exposing every port of the [workload]'s containers. */
  context(scope: AppScope)
  fun exposing(
      workload: Workload,
      type: ServiceType = ServiceType.CLUSTER_IP,
      portNaming: PortNaming = PortNaming.CONTAINER_AND_PORT,
      annotations: Map<String, String> = emptyMap(),
  ): ServiceRef = expose(workload, type, portNaming, annotations)

  /**
   * The Service [exposing] will give the workload [purpose] of the app, on its first [port]: for
   * two workloads that need each other's address. [exposing] checks the expectation holds.
   */
  context(scope: AppScope)
  fun expectedFor(purpose: String?, port: Int): ServiceRef {
    val name = workloadName(purpose)
    scope
        .once("expected-service:$name") { port }
        .also {
          check(it == port) { "Service '$name' expected on both port $it and $port" }
        }
    return ServiceRef(name, port, scope.namespace)
  }
}

context(scope: AppScope)
private fun expose(
    workload: Workload,
    type: ServiceType,
    portNaming: PortNaming,
    extraAnnotations: Map<String, String>,
): ServiceRef {
  val ports =
      workload.containers.flatMap { container ->
        container.ports.map {
          ServicePort.builder()
              .name(
                  when (portNaming) {
                    PortNaming.CONTAINER_AND_PORT -> "${container.name}-${it.name}"
                    PortNaming.PORT -> it.name
                  }
              )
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
      } + extraAnnotations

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
          .spec(
              ServiceSpec.builder()
                  .type(type.value)
                  .selector(workload.selector)
                  .ports(ports)
                  .build()
          )
          .build(),
  )
  val ref = ServiceRef(workload.name, ports.first().port.toInt(), scope.namespace)
  val expectedPort = scope.once("expected-service:${workload.name}") { ref.port }
  check(expectedPort == ref.port) {
    "Service '${workload.name}' was expected on port $expectedPort, but its first port is ${ref.port}"
  }
  return ref
}
