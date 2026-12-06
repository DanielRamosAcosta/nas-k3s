package dsl.networking

import dsl.AppScope
import dsl.Namespace
import dsl.workloads.Workload
import imports.k8s.IntOrString
import imports.k8s.KubeService
import imports.k8s.KubeServiceProps
import imports.k8s.ObjectMeta
import imports.k8s.ServicePort
import imports.k8s.ServiceSpec

class ServiceRef internal constructor(val name: String, val port: Int, namespace: Namespace) {
  val host = "$name.${namespace.value}.svc.cluster.local"

  fun url(scheme: String = "http") = "$scheme://$host:$port"
}

context(scope: AppScope)
fun ServiceFor(workload: Workload): ServiceRef {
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

  KubeService(
      scope.chart,
      "service-${workload.name}",
      KubeServiceProps.builder()
          .metadata(
              ObjectMeta.builder()
                  .name(workload.name)
                  .labels(workload.selector)
                  .annotations(
                      scrapedPort(workload)?.let { prometheusScrape(it.number, it.scrapePath!!) }
                  )
                  .build()
          )
          .spec(ServiceSpec.builder().selector(workload.selector).ports(ports).build())
          .build(),
  )
  return ServiceRef(workload.name, ports.first().port.toInt(), scope.namespace)
}

private fun prometheusScrape(port: Int, path: String) =
    mapOf(
        "prometheus.io/scrape" to "true",
        "prometheus.io/port" to "$port",
        "prometheus.io/path" to path,
    )

private fun scrapedPort(workload: Workload) =
    workload.containers
        .flatMap { it.ports }
        .filter { it.scrapePath != null }
        .also { check(it.size <= 1) { "Workload '${workload.name}' scrapes several ports" } }
        .singleOrNull()
