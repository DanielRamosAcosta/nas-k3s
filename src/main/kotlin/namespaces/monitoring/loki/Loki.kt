package namespaces.monitoring.loki

import dsl.AppScope
import dsl.config.ConfigMap
import dsl.config.toYaml
import dsl.networking.Service
import dsl.pod.http
import dsl.prometheus.Scrape
import dsl.workloads.StatefulSet
import platform.AppData
import platform.Cluster
import platform.Namespace
import platform.NasApp
import platform.ProbesWithStartup
import platform.Tmp
import versions.Images

/** Stores the logs of the cluster and the NAS, for Grafana and CrowdSec to query. */
object Loki : NasApp("loki", Namespace.MONITORING) {
  private const val PORT = 3100
  private const val DATA_DIR = "/var/lib/loki"

  val api = service(PORT)
  val pushUrl = "${api.url}/loki/api/v1/push"

  override fun AppScope.declare(cluster: Cluster) {
    val config = ConfigMap("local-config.yaml", lokiConfig(DATA_DIR, PORT).toYaml())
    val loki = StatefulSet {
      Container(Images.LOKI) {
        Port("loki", PORT)
        Scrape(PORT)
        Mounts {
          AppData("data") at DATA_DIR
          Tmp()
          config at "/etc/loki"
        }
        ProbesWithStartup(http("/ready"))
      }
    }
    Service(api, exposing = loki)
  }
}
