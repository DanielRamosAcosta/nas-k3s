package namespaces.arr.jdownloader

import dsl.AppScope
import dsl.networking.Service
import dsl.pod.http
import dsl.workloads.Deployment
import dsl.workloads.DeploymentStrategy
import platform.AppData
import platform.Cluster
import platform.MediaOwner
import platform.Namespace
import platform.NasApp
import platform.Port
import platform.SharedFolder
import platform.StandardProbes
import platform.Timezone
import platform.Variables
import versions.Images

object JDownloader : NasApp("jdownloader", Namespace.ARR) {
  private val api = service(5800)

  override fun AppScope.declare(cluster: Cluster) {
    val jdownloader = Deployment {
      replicas = 0
      // Two instances would overwrite each other's config files.
      strategy = DeploymentStrategy.RECREATE
      Container(Images.JDOWNLOADER) {
        Port(5800)
        Port("myjd", 3129)
        Env {
          // The image already runs as uid 1000; only the group differs.
          Variables("GROUP_ID" to MediaOwner.GID, "KEEP_APP_RUNNING" to 1)
          Timezone()
        }
        Mounts {
          AppData("config") at "/config"
          SharedFolder("downloads", "jdownloader") at "/output"
        }
        StandardProbes(http("/"))
      }
    }
    Service(api, exposing = jdownloader)
  }
}
