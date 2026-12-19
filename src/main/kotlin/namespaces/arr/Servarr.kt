package namespaces.arr

import dsl.AppScope
import dsl.networking.Service
import dsl.pod.PodScope
import dsl.pod.http
import dsl.sealedsecrets.SealedKey
import dsl.sealedsecrets.SharedSealedEntry
import dsl.workloads.Deployment
import platform.AppData
import platform.Cluster
import platform.MediaLibrary
import platform.MediaOwner
import platform.Namespace
import platform.NasApp
import platform.Port
import platform.StandardProbes
import platform.Timezone
import platform.Variables

/**
 * Radarr, Sonarr, Lidarr, Prowlarr…: the *arr apps built on the shared Servarr codebase. [library]
 * is the part of the media library the app manages (`movies`, `tv`…), mounted at `/data/<library>`;
 * none for the ones that never touch the media (Prowlarr).
 */
abstract class Servarr(
    name: String,
    private val image: String,
    private val port: Int,
    private val library: String? = null,
) : NasApp(name, Namespace.ARR) {
  val api = service(port)

  /** Its API key, sealed cluster-wide once: each app that calls the API emits its own copy. */
  protected fun sharedApiKey(key: SealedKey) =
      SharedSealedEntry(key.key, key.ciphertext, purpose = "$name-api-key", clusterWide = true)

  /** More of the pod; declared in the app, for the objects it mounts. */
  protected open fun AppScope.extra(): PodScope.() -> Unit = {}

  final override fun AppScope.declare(cluster: Cluster) {
    val extra = extra()
    val logFormatVariable = "${name.uppercase()}__LOG__CONSOLEFORMAT"
    val servarr = Deployment {
      extra()
      Container(image) {
        Port(port)
        Env {
          // hotio images already run as uid 1000 with umask 002; only the group differs.
          Variables("PGID" to MediaOwner.GID, logFormatVariable to "Clef")
          Timezone()
        }
        Mounts {
          AppData() at "/config"
          // Deluge mounts its downloads at the very same path, so imports are hardlinks.
          if (library != null) MediaLibrary(library) at "/data/$library"
        }
        // Allowed Hosts rejects the kubelet's probes, which arrive with the pod IP as Host.
        StandardProbes(http("/ping", host = "localhost"))
      }
    }
    Service(api, exposing = servarr)
  }
}
