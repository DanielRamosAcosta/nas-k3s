package namespaces.arr

import dsl.AppScope
import dsl.networking.Service
import dsl.pod.PodScope
import dsl.pod.Volume
import dsl.pod.http
import dsl.workloads.Deployment
import platform.Cluster
import platform.MediaLibrary
import platform.MediaOwner
import platform.Namespace
import platform.NasApp
import platform.NasDirectory
import platform.Port
import platform.StandardProbes
import platform.Timezone
import platform.Variables

/**
 * Radarr, Sonarr, Lidarr, Prowlarr…: the *arr apps built on the shared Servarr codebase. [library]
 * = false for the ones that never touch the media (Prowlarr).
 */
abstract class Servarr(
    name: String,
    private val image: String,
    private val port: Int,
    private val library: Boolean = true,
) : NasApp(name, Namespace.ARR) {
  val api = service(port)

  /** More of the pod, sharing its config volume; declared in the app, for the objects it mounts. */
  protected open fun AppScope.extra(): PodScope.(config: Volume) -> Unit = {}

  final override fun AppScope.declare(cluster: Cluster) {
    val extra = extra()
    val logFormatVariable = "${name.uppercase()}__LOG__CONSOLEFORMAT"
    // TODO [[Reorganizar el almacenamiento de data y cold-data]]: AppData(at = "/config")
    val config = NasDirectory("/data/arr/$name")
    val servarr = Deployment {
      extra(config)
      Container(image) {
        Port(port)
        Env {
          // hotio images already run as uid 1000 with umask 002; only the group differs.
          Variables("PGID" to MediaOwner.GID, logFormatVariable to "Clef")
          Timezone()
        }
        Mounts {
          config at "/config"
          // Deluge mounts the very same library at the very same path, so imports are hardlinks.
          if (library) MediaLibrary() at "/data"
        }
        // Allowed Hosts rejects the kubelet's probes, which arrive with the pod IP as Host.
        StandardProbes(http("/ping", host = "localhost"))
      }
    }
    Service(api, exposing = servarr)
  }
}
