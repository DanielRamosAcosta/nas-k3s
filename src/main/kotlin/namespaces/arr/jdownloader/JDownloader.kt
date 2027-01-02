package namespaces.arr.jdownloader

import dsl.AppScope
import dsl.networking.Reaches
import dsl.networking.Service
import dsl.pod.Gi
import dsl.pod.Memory
import dsl.pod.Mi
import dsl.pod.RunAsRoot
import dsl.pod.Unprivileged
import dsl.pod.WritableRootFilesystem
import dsl.pod.http
import dsl.workloads.Deployment
import dsl.workloads.DeploymentStrategy
import platform.AppData
import platform.AppUser
import platform.Cluster
import platform.Internet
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
      strategy = DeploymentStrategy.RECREATE
      RunAsRoot()
      Reaches(Internet.anyTcpPort)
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
        WritableRootFilesystem()
        Port(5800)
        Port("myjd", 3129)
        Env {
          Variables(
              "USER_ID" to AppUser.JDOWNLOADER.uid,
              "GROUP_ID" to AppUser.JDOWNLOADER.uid,
              "SUP_GROUP_IDS" to MEDIA_GROUP,
              "UMASK" to "0002",
              "KEEP_APP_RUNNING" to 1,
              // Java would only use a quarter of the limit.
              "JDOWNLOADER_MAX_MEM" to "2G",
          )
          Timezone()
        }
        Mounts {
          AppData("config") at "/config"
          SharedFolder("downloads", "jdownloader") at "/output"
        }
        Memory(typical = 512.Mi, max = 3.Gi)
        StandardProbes(http("/"))
      }
    }
    Service(api, exposing = jdownloader)
  }
}
