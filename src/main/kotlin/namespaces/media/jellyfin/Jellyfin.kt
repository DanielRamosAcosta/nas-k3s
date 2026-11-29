package namespaces.media.jellyfin

import dsl.App
import dsl.Namespace
import dsl.RootScope
import dsl.networking.IngressRoute
import dsl.networking.ServiceFor
import dsl.pod.HostPathType
import dsl.pod.http
import dsl.workloads.Deployment

private const val HOST = "media.danielramos.me"

context(_: RootScope)
fun Jellyfin(image: String) =
    App("jellyfin", Namespace.MEDIA) {
      val jellyfin = Deployment {
        FsGroup(1000)
        // Host groups owning the GPU device nodes (/dev/dri).
        SupplementalGroups(303, 26)
        Container(image) {
          Port(8096)
          Env { ConfigMap("JELLYFIN_PublishedServerUrl" to "https://$HOST") }
          Mounts {
            HostPath("/data/jellyfin/config", at = "/config")
            HostPath("/data/jellyfin/cache", at = "/cache")
            HostPath(
                "/cold-data/media",
                at = "/media",
                readOnly = true,
                type = HostPathType.DIRECTORY_OR_CREATE,
            )
          }
          Gpu()
          ProbesWithStartup(http("/health"))
        }
      }
      IngressRoute(ServiceFor(jellyfin), HOST)
    }
