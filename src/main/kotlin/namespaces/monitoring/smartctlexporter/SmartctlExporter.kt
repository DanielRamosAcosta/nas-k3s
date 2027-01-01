package namespaces.monitoring.smartctlexporter

import dsl.AppScope
import dsl.networking.Unrestricted
import dsl.pod.ContainerScope
import dsl.pod.PodScope
import dsl.pod.tcp
import platform.Disks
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
    RunAsRoot()
    TolerateNoSchedule()
  }

  override fun AppScope.configure(): ContainerScope.() -> Unit {
    Unrestricted()
    return {
      // The kernel asks for the first one to query a SATA disk, and for the second an NVMe one.
      Unprivileged("SYS_RAWIO", "SYS_ADMIN")
      Disks()
    }
  }
}
