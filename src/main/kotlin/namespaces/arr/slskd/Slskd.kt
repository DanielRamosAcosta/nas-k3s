package namespaces.arr.slskd

import dsl.AppScope
import dsl.config.ConfigMap
import dsl.config.toYaml
import dsl.networking.Service
import dsl.pod.http
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.Deployment
import dsl.workloads.DeploymentStrategy
import platform.AppData
import platform.Cluster
import platform.MediaLibrary
import platform.MediaOwner
import platform.Namespace
import platform.NasApp
import platform.Port
import platform.ProbesWithStartup
import platform.Timezone
import platform.Variables
import versions.Images

/**
 * The subset of slskd's `slskd.yml` we set. Reference:
 * https://github.com/slskd/slskd/blob/master/docs/config.md
 */
private data class SlskdConfig(val directories: Directories)

/** Where finished downloads go, and where they are written while in progress. */
private data class Directories(val downloads: String, val incomplete: String)

object Slskd : NasApp("slskd", Namespace.ARR) {
  private const val SHARED_DIR = "/music"
  private const val DOWNLOADS_DIR = "/downloads"
  private const val INCOMPLETE_DIR = "/incomplete"

  private val api = service(5030)

  override fun AppScope.declare(cluster: Cluster) {
    val config =
        ConfigMap("slskd.yml", SlskdConfig(Directories(DOWNLOADS_DIR, INCOMPLETE_DIR)).toYaml())
    val slskd = Deployment {
      replicas = 0
      // Two instances would share the SQLite databases and the Soulseek login.
      strategy = DeploymentStrategy.RECREATE
      RunAs(user = MediaOwner.UID, group = MediaOwner.GID)
      Container(Images.SLSKD) {
        Port(5030)
        Port("https", 5031)
        Port("slsk", 50300)
        Env {
          Variables("SLSKD_SHARED_DIR" to SHARED_DIR)
          SealedSecret(SlskdSecret.entries)
          Timezone()
        }
        Mounts {
          AppData() at "/app"
          MediaLibrary("music/library/all") at SHARED_DIR
          MediaLibrary("music/downloads") at DOWNLOADS_DIR
          MediaLibrary("music/incomplete") at INCOMPLETE_DIR
          config at "/app"
        }
        ProbesWithStartup(http("/health"))
      }
    }
    Service(api, exposing = slskd)
  }
}
