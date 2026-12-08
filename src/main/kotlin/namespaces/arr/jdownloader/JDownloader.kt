package namespaces.arr.jdownloader

import dsl.App
import dsl.RootScope
import dsl.networking.Service
import dsl.pod.http
import dsl.workloads.Deployment
import platform.App
import platform.AppData
import platform.MediaOwner
import platform.Namespace
import platform.Port
import platform.StandardProbes
import platform.Timezone
import platform.Variables

context(_: RootScope)
fun JDownloader(image: String) =
    App("jdownloader", Namespace.ARR) {
      val jdownloader = Deployment {
        Container(image) {
          Port(5800)
          Port("myjd", 3129)
          Env {
            Variables(
                "USER_ID" to MediaOwner.UID,
                "GROUP_ID" to MediaOwner.GID,
                "KEEP_APP_RUNNING" to 1,
                "DISPLAY_WIDTH" to 1920,
                "DISPLAY_HEIGHT" to 1080,
            )
            Timezone()
          }
          Mounts {
            AppData("config", at = "/config")
            // TODO [[Reorganizar el almacenamiento de data y cold-data]]: ColdData("downloads")
            HostPath("/cold-data/downloads", at = "/output")
          }
          StandardProbes(http("/"))
        }
      }
      Service.exposing(jdownloader)
    }
