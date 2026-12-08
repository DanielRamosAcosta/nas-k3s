package namespaces.media.jellyfin

import dsl.App
import dsl.RootScope
import dsl.config.ConfigMap
import dsl.networking.Service
import dsl.networking.ServiceRef
import dsl.pod.HostPathType
import dsl.pod.http
import dsl.traefik.IngressRoute
import dsl.workloads.Deployment
import platform.App
import platform.AppData
import platform.ConfigMap
import platform.Gpu
import platform.MediaLibrary
import platform.Namespace
import platform.Port
import platform.ProbesWithStartup
import platform.PublicHost
import platform.publishing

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
      val service = Service.exposing(jellyfin)
      IngressRoute.publishing(service, at = host)
      service
    }
