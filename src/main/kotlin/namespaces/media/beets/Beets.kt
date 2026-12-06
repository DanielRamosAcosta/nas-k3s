package namespaces.media.beets

import dsl.App
import dsl.Namespace
import dsl.RootScope
import dsl.networking.ServiceFor
import dsl.pod.http
import dsl.workloads.Deployment
import namespaces.MediaOwner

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
      ServiceFor(beets)
    }
