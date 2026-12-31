package namespaces.arr.deluge

import dsl.AppScope
import dsl.networking.Service
import dsl.pod.ContainerScope
import dsl.pod.http
import dsl.pod.tcp
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.Deployment
import dsl.workloads.DeploymentStrategy
import platform.AppData
import platform.Cluster
import platform.Exporter
import platform.GroupWritableCommand
import platform.MediaLibrary
import platform.Namespace
import platform.NasApp
import platform.Port
import platform.ShareMedia
import platform.StandardProbes
import platform.Timezone
import platform.Tmp
import platform.Variables
import versions.Images

object Deluge : NasApp("deluge", Namespace.ARR) {
  private const val PEER_PORT = 58946
  private const val DAEMON_PORT = 58846
  private const val CONFIG_DIR = "/config"

  val api = service(8112)

  override fun AppScope.declare(cluster: Cluster) {
    val deluge = Deployment {
      // Two daemons sharing /config can overwrite each other's torrent list.
      strategy = DeploymentStrategy.RECREATE
      ShareMedia()
      Container(Images.DELUGE) {
        Port(8112)
        GroupWritableCommand("deluge-web -d -c $CONFIG_DIR --loglevel=info")
        DelugeEnv()
        Mounts {
          AppData() at CONFIG_DIR
          Tmp()
        }
        StandardProbes(http("/"))
      }
      Container("daemon", Images.DELUGE) {
        Port("daemon", DAEMON_PORT)
        Port("peer-tcp", PEER_PORT)
        Port("peer-udp", PEER_PORT, udp = true)
        GroupWritableCommand("deluged -d -c $CONFIG_DIR --loglevel=info")
        DelugeEnv()
        Mounts {
          AppData() at CONFIG_DIR
          Tmp()
          // Only the downloads, never the library. Each *arr mounts its whole part of the library
          // at /data/<part>, so its torrents sit at the same path in both: hardlinked imports.
          MediaLibrary("torrents") at "/data/torrents"
          for (part in listOf("movies", "tv")) {
            MediaLibrary("$part/torrents", name = "$part-torrents") at "/data/$part/torrents"
          }
        }
        StandardProbes(tcp())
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

  private fun ContainerScope.DelugeEnv() = Env {
    // The image points it to a directory that only its own init creates.
    Value("TMPDIR", "/tmp")
    Timezone()
  }
}
