package namespaces.media.beets

import dsl.App
import dsl.RootScope
import dsl.config.Naming
import dsl.config.toYaml
import dsl.networking.Service
import dsl.pod.http
import dsl.workloads.Deployment
import platform.App
import platform.AppData
import platform.MediaLibrary
import platform.MediaOwner
import platform.Namespace
import platform.Port
import platform.StandardProbes
import platform.Timezone
import platform.Variables

private const val CONFIG_DIR = "/config"
private const val MUSIC_DIR = "/music"

context(_: RootScope)
fun Beets(image: String) =
    App("beets", Namespace.MEDIA) {
      val beets = Deployment {
        Container(image) {
          Port(8337)
          Env {
            Variables(*MediaOwner.linuxServerEnv)
            Timezone()
          }
          Mounts {
            AppData("data", at = CONFIG_DIR)
            MediaLibrary("music/library/all", at = MUSIC_DIR)
            File(
                "config.yaml",
                CONFIG_DIR,
                toYaml(beetsConfig(MUSIC_DIR, CONFIG_DIR), Naming.SNAKE_CASE),
            )
          }
          StandardProbes(http("/"))
        }
      }
      Service.exposing(beets)
    }
