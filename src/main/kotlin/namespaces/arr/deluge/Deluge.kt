package namespaces.arr.deluge

import dsl.AppScope
import dsl.networking.Service
import dsl.pod.http
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.Deployment
import dsl.workloads.DeploymentStrategy
import platform.AppData
import platform.Cluster
import platform.Exporter
import platform.MediaLibrary
import platform.MediaOwner
import platform.Namespace
import platform.NasApp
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
      replicas = 0
      // Two daemons sharing /config can overwrite each other's torrent list.
      strategy = DeploymentStrategy.RECREATE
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
          AppData() at "/config"
          // Only the downloads, never the library. Each *arr mounts its whole part of the library
          // at /data/<part>, so its torrents sit at the same path in both: hardlinked imports.
          MediaLibrary("torrents") at "/data/torrents"
          for (part in listOf("movies", "tv")) {
            MediaLibrary("$part/torrents", name = "$part-torrents") at "/data/$part/torrents"
          }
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
