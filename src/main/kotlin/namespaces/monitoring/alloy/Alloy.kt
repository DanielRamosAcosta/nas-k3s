package namespaces.monitoring.alloy

import dsl.AppScope
import dsl.config.ConfigMap
import dsl.networking.Reaches
import dsl.pod.ClusterAccess
import dsl.pod.HostPathType
import dsl.pod.Memory
import dsl.pod.Mi
import dsl.pod.RunAsRoot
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

object Alloy : NasApp("alloy", Namespace.MONITORING) {
  private const val PORT = 12345

  /** Not the default, inside a directory of the image that root needs a capability to enter. */
  private const val STORAGE = "/data"

  override fun AppScope.declare(cluster: Cluster) {
    val config = ConfigMap("config.alloy", alloyConfig(Loki.pushUrl))
    DaemonSet {
      TolerateNoSchedule()
      RunAsRoot()
      Reaches(Loki.api)
      Scrape(PORT)
      ClusterAccess { Allow("", listOf("pods"), "get", "watch", "list") }
      Container(Images.ALLOY) {
        Port(PORT)
        Args(
            "run",
            "/etc/alloy/config.alloy",
            "--server.http.listen-addr=0.0.0.0:$PORT",
            "--storage.path=$STORAGE",
            "--disable-reporting",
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
        Memory(typical = 192.Mi, max = 512.Mi)
        StandardProbes(http("/-/ready", port = PORT))
      }
    }
  }
}
