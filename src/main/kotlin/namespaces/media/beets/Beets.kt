package namespaces.media.beets

import dsl.App
import dsl.RootScope
import dsl.config.ConfigMap
import dsl.networking.Service
import dsl.pod.http
import dsl.workloads.Deployment
import platform.App
import platform.AppData
import platform.ConfigMap
import platform.MediaLibrary
import platform.MediaOwner
import platform.Namespace
import platform.Port
import platform.StandardProbes
import platform.Timezone

context(_: RootScope)
fun Beets(image: String) =
    App("beets", Namespace.MEDIA) {
      val beets = Deployment {
        Container(image) {
          Port(8337)
          Env {
            ConfigMap(*MediaOwner.linuxServerEnv)
            Timezone()
          }
          Mounts {
            AppData("data", at = "/data")
            MediaLibrary("music/library/all", at = "/music")
            File("config.yaml", "/config")
          }
          StandardProbes(http("/"))
        }
      }
      Service.exposing(beets)
    }
