package namespaces.system.genericdeviceplugin

import dsl.AppScope
import dsl.config.toCompactJson
import dsl.pod.HostPathType
import dsl.workloads.DaemonSet
import platform.Cluster
import platform.GPU_DEVICE
import platform.Namespace
import platform.NasApp
import versions.Images

/**
 * A device the plugin advertises to the kubelet. Reference:
 * https://github.com/squat/generic-device-plugin
 */
private data class Device(val groups: List<DeviceGroup>, val name: String)

/** [count] pods at once may use the [paths]. */
private data class DeviceGroup(val count: Int, val paths: List<DevicePath>)

private data class DevicePath(val path: String)

/** Lets several pods share the host GPU, as the extended resource `squat.ai/dri`. */
object GenericDevicePlugin : NasApp("generic-device-plugin", Namespace.SYSTEM) {
  override fun AppScope.declare(cluster: Cluster) {
    DaemonSet {
      TolerateNoSchedule()
      RunAsRoot(because = "the kubelet's plugin directory is only for root")
      Container(Images.GENERIC_DEVICE_PLUGIN) {
        val gpu =
            Device(
                groups =
                    listOf(
                        DeviceGroup(count = 10, paths = listOf(DevicePath("/dev/dri/renderD128")))
                    ),
                name = GPU_DEVICE,
            )
        Args("--device", gpu.toCompactJson())
        Mounts {
          HostPath("/var/lib/kubelet/device-plugins", type = HostPathType.DIRECTORY) at
              "/var/lib/kubelet/device-plugins"
          Mount(
              HostPath("/dev/dri", type = HostPathType.DIRECTORY),
              at = "/dev/dri",
              readOnly = true,
          )
        }
      }
    }
  }
}
