package namespaces.system.genericdeviceplugin

import dsl.AppScope
import dsl.config.toCompactJson
import dsl.pod.HostPathType
import dsl.pod.Memory
import dsl.pod.Mi
import dsl.pod.RunAsRoot
import dsl.workloads.DaemonSet
import platform.Cluster
import platform.DEVICE_DOMAIN
import platform.DISKS_DEVICE
import platform.GPU_DEVICE
import platform.Namespace
import platform.NasApp
import versions.Images

private data class Device(val groups: List<DeviceGroup>, val name: String)

private data class DeviceGroup(val count: Int, val paths: List<DevicePath>)

private data class DevicePath(
    val path: String,
    val permissions: String? = null,
    val optional: Boolean? = null,
)

/** The NVMe ones through their controller, which is what answers about their health. */
private val disks =
    listOf("sda", "sdb", "sdc", "sdd", "nvme0", "nvme1").map {
      DevicePath("/dev/$it", permissions = "r", optional = true)
    }

private val devices =
    listOf(
        Device(
            groups =
                listOf(DeviceGroup(count = 10, paths = listOf(DevicePath("/dev/dri/renderD128")))),
            name = GPU_DEVICE,
        ),
        Device(groups = listOf(DeviceGroup(count = 1, paths = disks)), name = DISKS_DEVICE),
    )

object GenericDevicePlugin : NasApp("generic-device-plugin", Namespace.SYSTEM) {
  override fun AppScope.declare(cluster: Cluster) {
    DaemonSet {
      TolerateNoSchedule()
      RunAsRoot()
      HostUsers()
      Container(Images.GENERIC_DEVICE_PLUGIN) {
        Args(
            "--domain",
            DEVICE_DOMAIN,
            *devices.flatMap { listOf("--device", it.toCompactJson()) }.toTypedArray(),
        )
        // Its default is in /dev, where a read-only mount leaves no room for it.
        TerminationMessagePath("/termination-log")
        Mounts {
          HostPath("/var/lib/kubelet/device-plugins", type = HostPathType.DIRECTORY) at
              "/var/lib/kubelet/device-plugins"
          Mount(HostPath("/dev", type = HostPathType.DIRECTORY), at = "/dev", readOnly = true)
        }
        Memory(typical = 32.Mi, max = 256.Mi)
      }
    }
  }
}
