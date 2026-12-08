package namespaces.monitoring.nodeexporter

import dsl.RootScope
import dsl.pod.HostPathType
import dsl.pod.probe
import dsl.pod.tcp
import platform.Exporter

context(_: RootScope)
fun NodeExporter(image: String) =
    Exporter(
        "node-exporter",
        image,
        port = 9100,
        probe = tcp(),
        daemonSet = true,
        pod = {
          HostNetwork()
          hostPID = true
          TolerateNoSchedule()
        },
    ) {
      Args(
          "--path.rootfs=/host",
          "--path.procfs=/host/proc",
          "--path.sysfs=/host/sys",
          "--collector.netdev",
          "--collector.netstat",
          "--collector.netclass",
      )
      Mounts {
        HostPath("/", at = "/host", readOnly = true, type = HostPathType.DIRECTORY)
        HostPath("/proc", at = "/host/proc", readOnly = true, type = HostPathType.DIRECTORY)
        HostPath("/sys", at = "/host/sys", readOnly = true, type = HostPathType.DIRECTORY)
      }
    }
