package namespaces.arr

import dsl.App
import dsl.Namespace
import dsl.RootScope
import dsl.networking.ServiceFor
import dsl.pod.http
import dsl.workloads.Deployment

/** Radarr, Sonarr, Lidarr…: the *arr apps built on the shared Servarr codebase. */
context(_: RootScope)
internal fun Servarr(name: String, image: String, port: Int) =
    App(name, Namespace.ARR) {
      val servarr = Deployment {
        Container(image) {
          Port(port)
          Env {
            ConfigMap(
                "PUID" to 1000,
                "PGID" to 100,
                "UMASK" to "002",
                "${name.uppercase()}__LOG__CONSOLEFORMAT" to "Clef",
            )
            Timezone()
          }
          Mounts {
            // TODO [[Reorganizar el almacenamiento de data y cold-data]]: AppData(at = "/config")
            HostPath("/data/arr/$name", at = "/config")
            // Deluge mounts the very same library at the very same path, so imports are hardlinks.
            MediaLibrary(at = "/data")
          }
          // Allowed Hosts rejects the kubelet's probes, which arrive with the pod IP as Host.
          StandardProbes(http("/ping", host = "localhost"))
        }
      }
      ServiceFor(servarr)
    }
