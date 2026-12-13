package namespaces.monitoring.alloy

import dsl.RootScope
import dsl.networking.ServiceRef
import dsl.pod.ClusterAccess
import dsl.pod.HostPathType
import dsl.pod.http
import dsl.prometheus.Scrape
import dsl.workloads.DaemonSet
import platform.App
import platform.AppData
import platform.Namespace
import platform.StandardProbes

private const val PORT = 12345

/** Ships the logs of every node to [loki]. */
context(_: RootScope)
fun Alloy(image: String, loki: ServiceRef) =
    App("alloy", Namespace.MONITORING) {
      DaemonSet {
        TolerateNoSchedule()
        Scrape(PORT)
        ClusterAccess { Allow("", listOf("pods"), "get", "watch", "list") }
        Container(image) {
          Args(
              "run",
              "/etc/alloy/config.alloy",
              "--server.http.listen-addr=0.0.0.0:$PORT",
              "--storage.path=/var/lib/alloy/data",
          )
          // Reads the host's logs, journal included, whatever their owner.
          Privileged()
          ReadOnlyRootFilesystem()
          Mounts {
            File("config.alloy", "/etc/alloy", alloyConfig(loki))
            AppData(at = "/var/lib/alloy/data", type = HostPathType.DIRECTORY_OR_CREATE)
            HostPath("/var/log", at = "/host/var/log", readOnly = true)
            HostPath(
                "/etc/machine-id",
                at = "/etc/machine-id",
                readOnly = true,
                type = HostPathType.FILE,
            )
          }
          StandardProbes(http("/-/ready", port = PORT))
        }
      }
    }
