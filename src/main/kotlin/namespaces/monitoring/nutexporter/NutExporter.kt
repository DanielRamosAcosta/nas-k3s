package namespaces.monitoring.nutexporter

import dsl.RootScope
import dsl.pod.probe
import dsl.pod.tcp
import dsl.sealedsecrets.SealedSecret
import platform.Exporter

context(_: RootScope)
fun NutExporter(image: String) =
    Exporter(
        "nut-exporter",
        image,
        port = 9199,
        probe = tcp(),
        // Scraped by VictoriaMetrics' nut-salicru job.
        scrape = false,
        daemonSet = true,
        pod = {
          HostNetwork(clusterDns = true)
          TolerateNoSchedule()
        },
    ) {
      Args("--nut.username=monuser")
      Env { SealedSecret(NutExporterSecret.entries) }
    }
