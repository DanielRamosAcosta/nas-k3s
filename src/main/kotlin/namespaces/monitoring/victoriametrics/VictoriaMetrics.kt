package namespaces.monitoring.victoriametrics

import dsl.AppScope
import dsl.config.ConfigMap
import dsl.config.toYaml
import dsl.networking.Service
import dsl.pod.ClusterAccess
import dsl.pod.http
import dsl.prometheus.Scrape
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.StatefulSet
import namespaces.monitoring.blackboxexporter.BlackboxExporter
import namespaces.monitoring.kubestatemetrics.KubeStateMetrics
import namespaces.monitoring.nutexporter.NutExporter
import platform.AppData
import platform.Cluster
import platform.Namespace
import platform.NasApp
import platform.Port
import platform.ProbesWithStartup
import platform.Tmp
import versions.Images

/** Scrapes and stores the cluster's metrics, downsampled as they age, for Grafana to query. */
object VictoriaMetrics : NasApp("victoriametrics", Namespace.MONITORING) {
  private const val PORT = 8428
  private const val CONFIG_DIR = "/etc/victoriametrics"
  private const val LICENSE_DIR = "/etc/vm-license"

  val api = service(PORT)

  override fun AppScope.declare(cluster: Cluster) {
    val license = SealedSecret(VictoriaMetricsLicense.entries, purpose = "license")
    val config =
        ConfigMap(
            "victoriametrics.yml",
            scrapeConfig(NutExporter.api, BlackboxExporter.api, KubeStateMetrics.api).toYaml(),
        )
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
      Container(Images.VICTORIAMETRICS) {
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
          AppData("data") at "/victoria-metrics-data"
          Tmp()
          config at CONFIG_DIR
          license at LICENSE_DIR
        }
        ProbesWithStartup(http("/-/healthy"))
      }
    }
    Service(api, exposing = victoriametrics)
  }
}
