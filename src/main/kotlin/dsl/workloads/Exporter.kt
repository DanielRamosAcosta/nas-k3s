package dsl.workloads

import dsl.AppScope
import dsl.networking.ServiceFor
import dsl.networking.ServiceRef
import dsl.pod.ContainerScope
import dsl.pod.http

/** `<app>-exporter`: a single container serving Prometheus metrics on [port]. */
context(_: AppScope)
fun Exporter(
    image: String,
    port: Int,
    healthPath: String = "/",
    content: ContainerScope.() -> Unit = {},
): ServiceRef {
  val exporter =
      Deployment("exporter") {
        Container(image) {
          MetricsPort(port)
          content()
          StandardProbes(http(healthPath))
        }
      }
  return ServiceFor(exporter)
}
