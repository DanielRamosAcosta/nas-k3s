package namespaces.arr.slskd

import dsl.App
import dsl.RootScope
import dsl.config.ConfigMap
import dsl.networking.Service
import dsl.pod.http
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.Deployment
import platform.App
import platform.ConfigMap
import platform.MediaLibrary
import platform.MediaOwner
import platform.Namespace
import platform.Port
import platform.ProbesWithStartup
import platform.Timezone

private const val SHARED_DIR = "/music"

context(_: RootScope)
fun Slskd(image: String) =
    App("slskd", Namespace.ARR) {
      val slskd = Deployment {
        RunAs(user = MediaOwner.UID, group = MediaOwner.GID)
        Container(image) {
          Port(5030)
          Port("https", 5031)
          Port("slsk", 50300)
          Env {
            ConfigMap("SLSKD_REMOTE_CONFIGURATION" to false, "SLSKD_SHARED_DIR" to SHARED_DIR)
            SealedSecret(Secrets.slskd)
            Timezone()
          }
          Mounts {
            // TODO [[Reorganizar el almacenamiento de data y cold-data]]: AppData(at = "/app")
            HostPath("/data/arr/slskd", at = "/app")
            MediaLibrary("music/library/all", at = SHARED_DIR)
            MediaLibrary("music/downloads", at = "/downloads")
            MediaLibrary("music/incomplete", at = "/incomplete")
            File("slskd.yml", "/app")
          }
          ProbesWithStartup(http("/health"))
        }
      }
      Service.exposing(slskd)
    }
