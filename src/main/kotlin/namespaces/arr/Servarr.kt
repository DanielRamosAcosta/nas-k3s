package namespaces.arr

import dsl.App
import dsl.RootScope
import dsl.networking.Service
import dsl.networking.ServiceRef
import dsl.pod.PodScope
import dsl.pod.Volume
import dsl.pod.hostPath
import dsl.pod.http
import dsl.workloads.Deployment
import platform.App
import platform.MediaLibrary
import platform.MediaOwner
import platform.Namespace
import platform.Port
import platform.StandardProbes
import platform.Timezone
import platform.Variables

/**
 * Radarr, Sonarr, Lidarr, Prowlarr…: the *arr apps built on the shared Servarr codebase. [library]
 * = false for the ones that never touch the media (Prowlarr).
 */
context(_: RootScope)
internal fun Servarr(
    name: String,
    image: String,
    port: Int,
    library: Boolean = true,
    pod: PodScope.(config: Volume) -> Unit = {},
): ServiceRef =
    App(name, Namespace.ARR) {
      // TODO [[Reorganizar el almacenamiento de data y cold-data]]: AppData(at = "/config")
      val config = hostPath("/data/arr/$name")
      val servarr = Deployment {
        pod(config)
        Container(image) {
          Port(port)
          Env {
            // hotio images already run as uid 1000 with umask 002; only the group differs.
            Variables(
                "PGID" to MediaOwner.GID,
                "${name.uppercase()}__LOG__CONSOLEFORMAT" to "Clef",
            )
            Timezone()
          }
          Mounts {
            Volume(config, at = "/config")
            // Deluge mounts the very same library at the very same path, so imports are hardlinks.
            if (library) MediaLibrary(at = "/data")
          }
          // Allowed Hosts rejects the kubelet's probes, which arrive with the pod IP as Host.
          StandardProbes(http("/ping", host = "localhost"))
        }
      }
      Service.exposing(servarr)
    }
