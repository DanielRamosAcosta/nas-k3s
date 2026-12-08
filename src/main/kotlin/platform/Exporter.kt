package platform

import dsl.AppScope
import dsl.RootScope
import dsl.networking.Service
import dsl.networking.ServiceRef
import dsl.pod.ContainerScope
import dsl.pod.PodScope
import dsl.pod.ProbeAction
import dsl.pod.http
import dsl.workloads.DaemonSet
import dsl.workloads.Deployment

/** `<app>-exporter`: the exporter of the app it lives in. */
context(_: AppScope)
fun Exporter(
    image: String,
    port: Int,
    probe: ProbeAction = http("/"),
    content: ContainerScope.() -> Unit = {},
): ServiceRef =
    exporter("exporter", image, port, probe, scrape = true, daemonSet = false, {}, content)

/**
 * A standalone exporter, its own app in the monitoring namespace: `<of>-exporter`, unless the
 * ecosystem knows it by another [name]. [scrape] = false when VictoriaMetrics reaches it through a
 * dedicated job instead of the Service annotations. [daemonSet] when it measures each node.
 */
context(_: RootScope)
fun Exporter(
    of: String,
    image: String,
    port: Int,
    name: String = "$of-exporter",
    probe: ProbeAction = http("/"),
    scrape: Boolean = true,
    daemonSet: Boolean = false,
    pod: PodScope.() -> Unit = {},
    content: ContainerScope.() -> Unit = {},
): ServiceRef =
    App(name, Namespace.MONITORING) {
      exporter(null, image, port, probe, scrape, daemonSet, pod, content)
    }

context(_: AppScope)
private fun exporter(
    purpose: String?,
    image: String,
    port: Int,
    probe: ProbeAction,
    scrape: Boolean,
    daemonSet: Boolean,
    pod: PodScope.() -> Unit,
    content: ContainerScope.() -> Unit,
): ServiceRef {
  val podContent: PodScope.() -> Unit = {
    pod()
    Container(image) {
      if (scrape) MetricsPort(port) else Port("metrics", port)
      content()
      StandardProbes(probe)
    }
  }
  val exporter = if (daemonSet) DaemonSet(purpose, podContent) else Deployment(purpose, podContent)
  return Service.exposing(exporter)
}
