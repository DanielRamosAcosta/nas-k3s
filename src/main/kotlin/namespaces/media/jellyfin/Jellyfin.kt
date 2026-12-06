package namespaces.media.jellyfin

import dsl.App
import dsl.Namespace
import dsl.RootScope
import dsl.networking.IngressRoute
import dsl.networking.PublicHost
import dsl.networking.ServiceFor
import dsl.networking.ServiceRef
import dsl.pod.HostPathType
import dsl.pod.http
import dsl.workloads.Deployment

context(_: RootScope)
fun Jellyfin(image: String): ServiceRef =
    App("jellyfin", Namespace.MEDIA) {
      val host = PublicHost("media")
      val jellyfin = Deployment {
        FsGroup(1000)
        // Host groups owning the GPU device nodes (/dev/dri).
        SupplementalGroups(303, 26)
        Container(image) {
          Port(8096)
          Env { ConfigMap("JELLYFIN_PublishedServerUrl" to host.url) }
          Mounts {
            AppData("config", at = "/config")
            AppData("cache", at = "/cache")
            MediaLibrary(at = "/media", readOnly = true, type = HostPathType.DIRECTORY_OR_CREATE)
          }
          Gpu()
          ProbesWithStartup(http("/health"))
        }
      }
      val service = ServiceFor(jellyfin)
      IngressRoute(service, host)
      service
    }
