package namespaces.arr.deluge

import dsl.AppScope
import dsl.networking.Service
import dsl.pod.http
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.Deployment
import platform.Cluster
import platform.Exporter
import platform.MediaLibrary
import platform.MediaOwner
import platform.Namespace
import platform.NasApp
import platform.NasDirectory
import platform.Port
import platform.StandardProbes
import platform.Timezone
import platform.Variables
import versions.Images

object Deluge : NasApp("deluge", Namespace.ARR) {
  private const val PEER_PORT = 58946

  val api = service(8112)

  override fun AppScope.declare(cluster: Cluster) {
    val deluge = Deployment {
      Container(Images.DELUGE) {
        Port(8112)
        Port("daemon", 58846)
        Port("peer-tcp", PEER_PORT)
        Port("peer-udp", PEER_PORT, udp = true)
        Env {
          Variables(*MediaOwner.linuxServerEnv, "DELUGE_LOGLEVEL" to "info")
          Timezone()
        }
        Mounts {
          // TODO [[Reorganizar el almacenamiento de data y cold-data]]: AppData(at = "/config")
          NasDirectory("/data/arr/deluge") at "/config"
          // The *arr apps mount the very same library at the very same path: hardlinked imports.
          MediaLibrary() at "/data"
        }
        StandardProbes(http("/"))
      }
    }
    Service(api, exposing = deluge)

    Exporter(Images.DELUGE_EXPORTER, port = 8011) {
      Env {
        Variables("DELUGE_URL" to api.url)
        SealedSecret(DelugeExporterSecret.entries)
      }
    }
  }
}
