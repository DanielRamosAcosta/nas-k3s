package namespaces.monitoring.victoriametrics

import dsl.AppScope
import dsl.config.ConfigMap
import dsl.config.toYaml
import dsl.networking.PodSelector
import dsl.networking.Reaches
import dsl.networking.Service
import dsl.pod.ClusterAccess
import dsl.pod.Gi
import dsl.pod.Memory
import dsl.pod.Mi
import dsl.pod.http
import dsl.prometheus.Scrape
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.StatefulSet
import namespaces.monitoring.blackboxexporter.BlackboxExporter
import namespaces.monitoring.kubestatemetrics.KubeStateMetrics
import namespaces.monitoring.nutexporter.NutExporter
import platform.AppData
import platform.Cluster
import platform.CoreDns
import platform.MetricsCollector
import platform.Namespace
import platform.NasApp
import platform.Port
import platform.ProbesWithStartup
import platform.SELECTOR_LABEL
import platform.Tmp
import platform.kubelet
import versions.Images

object VictoriaMetrics : NasApp("victoriametrics", Namespace.MONITORING), MetricsCollector {
  private const val PORT = 8428
  private const val CONFIG_DIR = "/etc/victoriametrics"
  private const val LICENSE_DIR = "/etc/vm-license"

  val api = service(PORT)

  override val collectorPods = PodSelector(namespace.value, mapOf(SELECTOR_LABEL to name))

  override fun AppScope.declare(cluster: Cluster) {
    val license = SealedSecret(VictoriaMetricsLicense.entries, purpose = "license")
    val config =
        ConfigMap(
            "victoriametrics.yml",
            scrapeConfig(NutExporter.api, BlackboxExporter.api, KubeStateMetrics.api).toYaml(),
        )
    val victoriametrics = StatefulSet {
      Reaches(BlackboxExporter.api, KubeStateMetrics.api, NutExporter.api, CoreDns.metrics, kubelet)
      ClusterAccess {
        Allow(
            "",
            listOf("nodes", "services", "endpoints", "pods"),
            "get",
            "watch",
            "list",
        )
        Allow("", listOf("nodes/metrics"), "get")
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
        Memory(typical = 512.Mi, max = 3.Gi)
      }
    }
    Service(api, exposing = victoriametrics)
  }
}
