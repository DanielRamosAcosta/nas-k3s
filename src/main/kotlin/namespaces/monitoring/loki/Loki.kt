package namespaces.monitoring.loki

import dsl.RootScope
import dsl.config.Naming
import dsl.config.toYaml
import dsl.networking.Service
import dsl.networking.ServiceRef
import dsl.pod.http
import dsl.prometheus.Scrape
import dsl.workloads.StatefulSet
import platform.App
import platform.AppData
import platform.Namespace
import platform.ProbesWithStartup

private const val PORT = 3100
private const val DATA_DIR = "/var/lib/loki"

/** Stores the logs of the cluster and the NAS, for Grafana and CrowdSec to query. */
context(_: RootScope)
fun Loki(image: String): ServiceRef =
    App("loki", Namespace.MONITORING) {
      val loki = StatefulSet {
        Container(image) {
          Port("loki", PORT)
          Scrape(PORT)
          Mounts {
            AppData("data", at = DATA_DIR)
            File(
                "local-config.yaml",
                "/etc/loki",
                toYaml(lokiConfig(DATA_DIR, PORT), Naming.SNAKE_CASE),
            )
          }
          ProbesWithStartup(http("/ready"))
        }
      }
      Service.exposing(loki)
    }
