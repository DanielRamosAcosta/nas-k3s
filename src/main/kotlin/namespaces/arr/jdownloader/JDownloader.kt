package namespaces.arr.jdownloader

import dsl.AppScope
import dsl.networking.Service
import dsl.pod.http
import dsl.workloads.Deployment
import dsl.workloads.DeploymentStrategy
import platform.AppData
import platform.AppUser
import platform.Cluster
import platform.MEDIA_GROUP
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
      // Two instances would overwrite each other's config files.
      strategy = DeploymentStrategy.RECREATE
      RunAsRoot(because = "its supervisor needs it; JDownloader itself runs as USER_ID")
      Container(Images.JDOWNLOADER) {
        Unprivileged(
            "CHOWN",
            "DAC_OVERRIDE",
            "FOWNER",
            "KILL",
            "NET_BIND_SERVICE",
            "SETGID",
            "SETUID",
        )
        WritableRootFilesystem(because = "its init scripts write all over the image")
        Port(5800)
        Port("myjd", 3129)
        Env {
          Variables(
              "USER_ID" to AppUser.JDOWNLOADER.uid,
              "GROUP_ID" to AppUser.JDOWNLOADER.uid,
              "SUP_GROUP_IDS" to MEDIA_GROUP,
              "UMASK" to "0002",
              "KEEP_APP_RUNNING" to 1,
          )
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
