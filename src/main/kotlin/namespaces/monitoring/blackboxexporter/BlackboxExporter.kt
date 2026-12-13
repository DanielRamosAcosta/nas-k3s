package namespaces.monitoring.blackboxexporter

import dsl.RootScope
import dsl.config.Naming
import dsl.config.toYaml
import dsl.pod.http
import dsl.pod.probe
import platform.Exporter

context(_: RootScope)
fun BlackboxExporter(image: String) =
    Exporter(
        "blackbox-exporter",
        image,
        port = 9115,
        probe = http("/-/healthy"),
        // A prober: VictoriaMetrics calls /probe?target=… from its blackbox-* jobs.
        scrape = false,
    ) {
      val config = BlackboxConfig(BlackboxModule.entries.associate { it.key to it.module })
      Mounts { File("config.yml", "/etc/blackbox_exporter", toYaml(config, Naming.SNAKE_CASE)) }
    }
