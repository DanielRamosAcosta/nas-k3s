package namespaces.monitoring.nodeexporter

import dsl.AppScope
import dsl.networking.Unrestricted
import dsl.pod.ContainerScope
import dsl.pod.HostPathType
import dsl.pod.PodScope
import dsl.pod.tcp
import platform.Exporter
import versions.Images

object NodeExporter :
    Exporter("node-exporter", Images.NODE_EXPORTER, port = 9100, probe = tcp(), daemonSet = true) {
  override fun PodScope.pod() {
    HostNetwork()
    hostPID = true
    TolerateNoSchedule()
  }

  override fun AppScope.configure(): ContainerScope.() -> Unit {
    Unrestricted()
    return {
      Args(
          "--path.rootfs=/host",
          "--path.procfs=/host/proc",
          "--path.sysfs=/host/sys",
      )
      Mounts {
        Mount(HostPath("/", type = HostPathType.DIRECTORY), at = "/host", readOnly = true)
        Mount(HostPath("/proc", type = HostPathType.DIRECTORY), at = "/host/proc", readOnly = true)
        Mount(HostPath("/sys", type = HostPathType.DIRECTORY), at = "/host/sys", readOnly = true)
      }
    }
  }
}
