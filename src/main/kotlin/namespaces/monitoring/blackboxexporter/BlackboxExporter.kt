package namespaces.monitoring.blackboxexporter

import dsl.RootScope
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
      Mounts { File("config.yml", "/etc/blackbox_exporter") }
    }
