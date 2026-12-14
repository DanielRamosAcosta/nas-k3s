package namespaces.monitoring.nutexporter

import dsl.AppScope
import dsl.pod.ContainerScope
import dsl.pod.PodScope
import dsl.pod.tcp
import dsl.sealedsecrets.SealedSecret
import platform.Exporter
import versions.Images

object NutExporter :
    Exporter(
        "nut-exporter",
        Images.NUT_EXPORTER,
        port = 9199,
        probe = tcp(),
        // Scraped by VictoriaMetrics' nut-salicru job.
        scrape = false,
        daemonSet = true,
    ) {
  override fun PodScope.pod() {
    HostNetwork(clusterDns = true)
    TolerateNoSchedule()
  }

  override fun AppScope.configure(): ContainerScope.() -> Unit = {
    Args("--nut.username=monuser")
    Env { SealedSecret(NutExporterSecret.entries) }
  }
}
