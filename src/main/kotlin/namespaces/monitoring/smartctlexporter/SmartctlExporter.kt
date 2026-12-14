package namespaces.monitoring.smartctlexporter

import dsl.AppScope
import dsl.pod.ContainerScope
import dsl.pod.HostPathType
import dsl.pod.PodScope
import dsl.pod.tcp
import platform.Exporter
import versions.Images

object SmartctlExporter :
    Exporter(
        "smartctl-exporter",
        Images.SMARTCTL_EXPORTER,
        port = 9633,
        probe = tcp(),
        daemonSet = true,
    ) {
  override fun PodScope.pod() {
    RunAs(user = 0, group = 0)
    TolerateNoSchedule()
  }

  override fun AppScope.configure(): ContainerScope.() -> Unit = {
    Privileged()
    ReadOnlyRootFilesystem()
    Mounts {
      HostPath("/dev", type = HostPathType.DIRECTORY) at "/dev"
      Mount(HostPath("/run/udev", type = HostPathType.DIRECTORY), at = "/run/udev", readOnly = true)
    }
  }
}
