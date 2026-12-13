package namespaces.arr.slskd

import dsl.App
import dsl.RootScope
import dsl.config.toYaml
import dsl.networking.Service
import dsl.pod.http
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.Deployment
import platform.App
import platform.MediaLibrary
import platform.MediaOwner
import platform.Namespace
import platform.Port
import platform.ProbesWithStartup
import platform.Timezone
import platform.Variables

private const val SHARED_DIR = "/music"
private const val DOWNLOADS_DIR = "/downloads"
private const val INCOMPLETE_DIR = "/incomplete"

/**
 * The subset of slskd's `slskd.yml` we set. Reference:
 * https://github.com/slskd/slskd/blob/master/docs/config.md
 */
private data class SlskdConfig(val directories: Directories)

/** Where finished downloads go, and where they are written while in progress. */
private data class Directories(val downloads: String, val incomplete: String)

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
            Variables("SLSKD_SHARED_DIR" to SHARED_DIR)
            SealedSecret(SlskdSecret.entries)
            Timezone()
          }
          Mounts {
            // TODO [[Reorganizar el almacenamiento de data y cold-data]]: AppData(at = "/app")
            HostPath("/data/arr/slskd", at = "/app")
            MediaLibrary("music/library/all", at = SHARED_DIR)
            MediaLibrary("music/downloads", at = DOWNLOADS_DIR)
            MediaLibrary("music/incomplete", at = INCOMPLETE_DIR)
            File(
                "slskd.yml",
                "/app",
                toYaml(SlskdConfig(Directories(DOWNLOADS_DIR, INCOMPLETE_DIR))),
            )
          }
          ProbesWithStartup(http("/health"))
        }
      }
      Service.exposing(slskd)
    }
