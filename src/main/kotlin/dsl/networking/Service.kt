package dsl.networking

import dsl.AppScope
import dsl.objectMeta
import dsl.workloads.Workload
import io.fabric8.kubernetes.api.model.IntOrString
import io.fabric8.kubernetes.api.model.ServiceBuilder
import io.fabric8.kubernetes.api.model.ServicePortBuilder
import io.fabric8.kubernetes.api.model.ServiceSpecBuilder

/**
 * A Service by name, port and namespace: a plain value, so an app can hand it to others before
 * anything renders. [Service] checks the Service it emits is this one.
 */
class ServiceRef(val name: String, val port: Int, val namespace: String) {
  val host = "$name.$namespace.svc.cluster.local"
  val endpoint = "$host:$port"
  val url = url("http")
  /** The short form, for clients in the Service's own namespace. */
  val localUrl = "http://$name:$port"

  fun url(scheme: String) = "$scheme://$endpoint"
}

/** `LoadBalancer` publishes the Service on the node's own ports, through k3s's ServiceLB. */
enum class ServiceType(internal val value: String?) {
  CLUSTER_IP(null),
  LOAD_BALANCER("LoadBalancer"),
}

/**
 * Emits the Service [declared], exposing every port of the [exposing] workload's containers under
 * the port's own name; fails unless the workload is the one the declaration names, on the declared
 * first port.
 */
context(scope: AppScope)
fun Service(
    declared: ServiceRef,
    exposing: Workload,
    type: ServiceType = ServiceType.CLUSTER_IP,
    annotations: Map<String, String> = emptyMap(),
) {
  check(declared.namespace == scope.namespace) {
    "Service '${declared.name}' is declared in '${declared.namespace}', not in '${scope.namespace}'"
  }
  check(exposing.name == declared.name) {
    "Service '${declared.name}' cannot expose workload '${exposing.name}'"
  }
  val emitted = expose(exposing, type, annotations)
  check(emitted.port == declared.port) {
    "Service '${declared.name}' is declared on port ${declared.port}, but its first port is ${emitted.port}"
  }
}

/** A Service no other app refers to, so nothing to check it against. */
context(scope: AppScope)
internal fun UndeclaredService(exposing: Workload): ServiceRef =
    expose(exposing, ServiceType.CLUSTER_IP, emptyMap())

context(scope: AppScope)
private fun expose(
    workload: Workload,
    type: ServiceType,
    extraAnnotations: Map<String, String>,
): ServiceRef {
  val ports =
      workload.containers.flatMap { container ->
        container.ports.map {
          ServicePortBuilder()
              .withName(it.name)
              .withPort(it.number)
              .withTargetPort(IntOrString(it.number))
              .withProtocol(if (it.udp) "UDP" else null)
              .build()
        }
      }
  val annotations =
      workload.containers.fold(emptyMap<String, String>()) { all, container ->
        val clash = all.keys intersect container.serviceAnnotations.keys
        check(clash.isEmpty()) { "Workload '${workload.name}' sets $clash twice on its Service" }
        all + container.serviceAnnotations
      } + extraAnnotations

  scope.add(
      ServiceBuilder()
          .withMetadata(objectMeta(workload.name, workload.selector, annotations))
          .withSpec(
              ServiceSpecBuilder()
                  .withType(type.value)
                  .addToSelector(workload.selector)
                  .withPorts(ports)
                  .build()
          )
          .build()
  )
  return ServiceRef(workload.name, ports.first().port, scope.namespace)
}
