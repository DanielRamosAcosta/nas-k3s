package platform

import dsl.AppScope
import dsl.networking.Service
import dsl.networking.UndeclaredService
import dsl.pod.ContainerScope
import dsl.pod.Memory
import dsl.pod.Mi
import dsl.pod.PodScope
import dsl.pod.ProbeAction
import dsl.pod.http
import dsl.workloads.DaemonSet
import dsl.workloads.Deployment
import dsl.workloads.Workload

context(_: AppScope)
fun Exporter(
    image: String,
    port: Int,
    probe: ProbeAction = http("/"),
    pod: PodScope.() -> Unit = {},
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
          pod,
          content,
      )
  )
}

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
      Memory(typical = 32.Mi, max = 256.Mi)
      if (scrape) MetricsPort(port) else Port("metrics", port)
      content()
      StandardProbes(probe)
    }
  }
  return if (daemonSet) DaemonSet(purpose, podContent) else Deployment(purpose, podContent)
}
