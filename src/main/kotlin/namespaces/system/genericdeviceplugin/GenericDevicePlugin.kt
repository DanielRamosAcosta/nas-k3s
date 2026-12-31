package namespaces.system.genericdeviceplugin

import dsl.AppScope
import dsl.config.toCompactJson
import dsl.pod.HostPathType
import dsl.workloads.DaemonSet
import platform.Cluster
import platform.DEVICE_DOMAIN
import platform.DISKS_DEVICE
import platform.GPU_DEVICE
import platform.Namespace
import platform.NasApp
import versions.Images

/**
 * A device the plugin advertises to the kubelet. Reference:
 * https://github.com/squat/generic-device-plugin
 */
private data class Device(val groups: List<DeviceGroup>, val name: String)

/** [count] pods at once may use the [paths], all of them together. */
private data class DeviceGroup(val count: Int, val paths: List<DevicePath>)

private data class DevicePath(
    val path: String,
    /** Any of `r`, `w` and `m` (create the device file); all of them by default. */
    val permissions: String? = null,
    /** Whether the rest of the group is shared without it when it does not exist. */
    val optional: Boolean? = null,
)

/** The NVMe ones through their controller, which is what answers about their health. */
private val disks =
    listOf("sda", "sdb", "sdc", "sdd", "nvme0", "nvme1").map {
      // Optional, so that a dead disk does not leave the others unwatched.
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

/** Gives pods access to devices of the host, as extended resources such as `squat.ai/dri`. */
object GenericDevicePlugin : NasApp("generic-device-plugin", Namespace.SYSTEM) {
  override fun AppScope.declare(cluster: Cluster) {
    DaemonSet {
      TolerateNoSchedule()
      RunAsRoot(because = "the kubelet's plugin directory is only for root")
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
          // To see which devices exist; it cannot open them.
          Mount(HostPath("/dev", type = HostPathType.DIRECTORY), at = "/dev", readOnly = true)
        }
      }
    }
  }
}
