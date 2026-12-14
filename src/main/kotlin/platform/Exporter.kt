package platform

import dsl.AppScope
import dsl.networking.Service
import dsl.networking.UndeclaredService
import dsl.pod.ContainerScope
import dsl.pod.PodScope
import dsl.pod.ProbeAction
import dsl.pod.http
import dsl.workloads.DaemonSet
import dsl.workloads.Deployment
import dsl.workloads.Workload

/** `<app>-exporter`: the exporter of the app it lives in. */
context(_: AppScope)
fun Exporter(
    image: String,
    port: Int,
    probe: ProbeAction = http("/"),
    content: ContainerScope.() -> Unit = {},
) {
  UndeclaredService(
      exporterWorkload(
          "exporter",
          image,
          port,
          probe,
          scrape = true,
          daemonSet = false,
          {},
          content,
      )
  )
}

/**
 * A standalone exporter, its own app [name] in the monitoring namespace. [scrape] = false when
 * VictoriaMetrics reaches it through a dedicated job instead of the Service annotations.
 * [daemonSet] when it measures each node.
 */
abstract class Exporter(
    name: String,
    private val image: String,
    private val port: Int,
    private val probe: ProbeAction = http("/"),
    private val scrape: Boolean = true,
    private val daemonSet: Boolean = false,
) : NasApp(name, Namespace.MONITORING) {
  val api = service(port)

  protected open fun PodScope.pod() {}

  /** The exporter's container; declared in the app, for the objects it mounts. */
  protected abstract fun AppScope.configure(): ContainerScope.() -> Unit

  final override fun AppScope.declare(cluster: Cluster) {
    val exporter =
        exporterWorkload(null, image, port, probe, scrape, daemonSet, { pod() }, configure())
    Service(api, exposing = exporter)
  }
}

context(_: AppScope)
private fun exporterWorkload(
    purpose: String?,
    image: String,
    port: Int,
    probe: ProbeAction,
    scrape: Boolean,
    daemonSet: Boolean,
    pod: PodScope.() -> Unit,
    content: ContainerScope.() -> Unit,
): Workload {
  val podContent: PodScope.() -> Unit = {
    pod()
    Container(image) {
      if (scrape) MetricsPort(port) else Port("metrics", port)
      content()
      StandardProbes(probe)
    }
  }
  return if (daemonSet) DaemonSet(purpose, podContent) else Deployment(purpose, podContent)
}
