package namespaces.monitoring.smartctlexporter

import dsl.RootScope
import dsl.pod.HostPathType
import dsl.pod.probe
import dsl.pod.tcp
import platform.Exporter

context(_: RootScope)
fun SmartctlExporter(image: String) =
    Exporter(
        "smartctl-exporter",
        image,
        port = 9633,
        probe = tcp(),
        daemonSet = true,
        pod = {
          RunAs(user = 0, group = 0)
          TolerateNoSchedule()
        },
    ) {
      Privileged()
      ReadOnlyRootFilesystem()
      Mounts {
        HostPath("/dev", at = "/dev", type = HostPathType.DIRECTORY)
        HostPath("/run/udev", at = "/run/udev", readOnly = true, type = HostPathType.DIRECTORY)
      }
    }
