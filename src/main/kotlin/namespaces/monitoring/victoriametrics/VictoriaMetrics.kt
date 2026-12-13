package namespaces.monitoring.victoriametrics

import dsl.RootScope
import dsl.config.Naming
import dsl.config.toYaml
import dsl.networking.Service
import dsl.networking.ServiceRef
import dsl.pod.ClusterAccess
import dsl.pod.http
import dsl.prometheus.Scrape
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.StatefulSet
import platform.App
import platform.AppData
import platform.Namespace
import platform.Port
import platform.ProbesWithStartup

private const val PORT = 8428
private const val CONFIG_DIR = "/etc/victoriametrics"
private const val LICENSE_DIR = "/etc/vm-license"

/** Scrapes and stores the cluster's metrics, downsampled as they age, for Grafana to query. */
context(_: RootScope)
fun VictoriaMetrics(
    image: String,
    nut: ServiceRef,
    blackbox: ServiceRef,
    kubeStateMetrics: ServiceRef,
): ServiceRef =
    App("victoriametrics", Namespace.MONITORING) {
      val license = SealedSecret(VictoriaMetricsLicense.entries, purpose = "license")
      val victoriametrics = StatefulSet {
        ClusterAccess {
          Allow(
              "",
              listOf("nodes", "nodes/proxy", "services", "endpoints", "pods"),
              "get",
              "watch",
              "list",
          )
          AllowUrls(listOf("/metrics"), "get")
        }
        Container(image) {
          Args(
              "-promscrape.config=$CONFIG_DIR/victoriametrics.yml",
              "-retentionPeriod=100y",
              "-downsampling.period=90d:1m",
              "-downsampling.period=360d:5m",
              "-licenseFile=$LICENSE_DIR/${VictoriaMetricsLicense.LICENSE.key}",
          )
          Port(PORT)
          Scrape(PORT)
          Mounts {
            AppData("data", at = "/victoria-metrics-data")
            File(
                "victoriametrics.yml",
                CONFIG_DIR,
                toYaml(scrapeConfig(nut, blackbox, kubeStateMetrics), Naming.SNAKE_CASE),
            )
            File(license, LICENSE_DIR)
          }
          ProbesWithStartup(http("/-/healthy"))
        }
      }
      Service.exposing(victoriametrics)
    }
