package namespaces.system.genericdeviceplugin

import dsl.RootScope
import dsl.config.toCompactJson
import dsl.pod.HostPathType
import dsl.workloads.DaemonSet
import platform.App
import platform.GPU_DEVICE
import platform.Namespace

/**
 * A device the plugin advertises to the kubelet. Reference:
 * https://github.com/squat/generic-device-plugin
 */
private data class Device(val groups: List<DeviceGroup>, val name: String)

/** [count] pods at once may use the [paths]. */
private data class DeviceGroup(val count: Int, val paths: List<DevicePath>)

private data class DevicePath(val path: String)

/** Lets several pods share the host GPU, as the extended resource `squat.ai/dri`. */
context(_: RootScope)
fun GenericDevicePlugin(image: String) =
    App("generic-device-plugin", Namespace.SYSTEM) {
      DaemonSet {
        TolerateNoSchedule()
        Container(image) {
          val gpu =
              Device(
                  groups =
                      listOf(
                          DeviceGroup(count = 10, paths = listOf(DevicePath("/dev/dri/renderD128")))
                      ),
                  name = GPU_DEVICE,
              )
          Args("--device", toCompactJson(gpu))
          Mounts {
            HostPath(
                "/var/lib/kubelet/device-plugins",
                at = "/var/lib/kubelet/device-plugins",
                type = HostPathType.DIRECTORY,
            )
            HostPath("/dev", at = "/dev", type = HostPathType.DIRECTORY)
          }
          Privileged()
        }
      }
    }
