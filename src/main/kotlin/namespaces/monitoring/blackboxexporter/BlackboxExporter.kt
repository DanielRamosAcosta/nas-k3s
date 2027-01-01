package namespaces.monitoring.blackboxexporter

import dsl.AppScope
import dsl.config.ConfigMap
import dsl.config.toYaml
import dsl.networking.Reaches
import dsl.pod.ContainerScope
import dsl.pod.PodScope
import dsl.pod.http
import platform.Exporter
import platform.Internet
import versions.Images

object BlackboxExporter :
    Exporter(
        "blackbox-exporter",
        Images.BLACKBOX_EXPORTER,
        port = 9115,
        probe = http("/-/healthy"),
        // A prober: VictoriaMetrics calls /probe?target=… from its blackbox-* jobs.
        scrape = false,
    ) {
  override fun PodScope.pod() {
    Reaches(Internet.https, Internet.udp(53))
  }

  override fun AppScope.configure(): ContainerScope.() -> Unit {
    val config =
        ConfigMap(
            "config.yml",
            BlackboxConfig(BlackboxModule.entries.associate { it.key to it.module }).toYaml(),
        )
    return { Mounts { config at "/etc/blackbox_exporter" } }
  }
}
