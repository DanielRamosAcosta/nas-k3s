package namespaces.monitoring.alloy

import dsl.AppScope
import dsl.config.ConfigMap
import dsl.pod.ClusterAccess
import dsl.pod.HostPathType
import dsl.pod.http
import dsl.prometheus.Scrape
import dsl.workloads.DaemonSet
import namespaces.monitoring.loki.Loki
import platform.AppData
import platform.Cluster
import platform.Namespace
import platform.NasApp
import platform.Port
import platform.StandardProbes
import platform.Tmp
import versions.Images

/** Ships the logs of every node to Loki. */
object Alloy : NasApp("alloy", Namespace.MONITORING) {
  private const val PORT = 12345

  /** Not the default, inside a directory of the image that root needs a capability to enter. */
  private const val STORAGE = "/data"

  override fun AppScope.declare(cluster: Cluster) {
    val config = ConfigMap("config.alloy", alloyConfig(Loki.pushUrl))
    DaemonSet {
      TolerateNoSchedule()
      RunAsRoot(because = "the host's logs belong to root and nobody else can read them")
      Scrape(PORT)
      ClusterAccess { Allow("", listOf("pods"), "get", "watch", "list") }
      Container(Images.ALLOY) {
        Port(PORT)
        Args(
            "run",
            "/etc/alloy/config.alloy",
            "--server.http.listen-addr=0.0.0.0:$PORT",
            "--storage.path=$STORAGE",
        )
        Mounts {
          config at "/etc/alloy"
          AppData() at STORAGE
          Tmp()
          Mount(HostPath("/var/log"), at = "/host/var/log", readOnly = true)
          Mount(
              HostPath("/etc/machine-id", type = HostPathType.FILE),
              at = "/etc/machine-id",
              readOnly = true,
          )
        }
        StandardProbes(http("/-/ready", port = PORT))
      }
    }
  }
}
