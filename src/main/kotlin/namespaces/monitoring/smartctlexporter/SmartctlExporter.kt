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
    RunAsRoot(because = "it sends raw commands to the disks")
    TolerateNoSchedule()
  }

  override fun AppScope.configure(): ContainerScope.() -> Unit = {
    // Without it the container cannot open the disks in /dev.
    Privileged()
    Mounts {
      HostPath("/dev", type = HostPathType.DIRECTORY) at "/dev"
      Mount(HostPath("/run/udev", type = HostPathType.DIRECTORY), at = "/run/udev", readOnly = true)
    }
  }
}
