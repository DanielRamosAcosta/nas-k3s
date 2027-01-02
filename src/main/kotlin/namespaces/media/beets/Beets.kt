package namespaces.media.beets

import dsl.AppScope
import dsl.config.ConfigMap
import dsl.config.toYaml
import dsl.networking.Reaches
import dsl.networking.Service
import dsl.pod.Gi
import dsl.pod.Memory
import dsl.pod.Mi
import dsl.pod.http
import dsl.workloads.Deployment
import dsl.workloads.DeploymentStrategy
import namespaces.databases.sqlite.SqliteDatabase
import namespaces.databases.sqlite.UsesSqlite
import platform.AppData
import platform.Cluster
import platform.GroupWritableCommand
import platform.Internet
import platform.MediaLibrary
import platform.Namespace
import platform.NasApp
import platform.Port
import platform.ShareMedia
import platform.StandardProbes
import platform.Timezone
import platform.Tmp
import versions.Images

object Beets : NasApp("beets", Namespace.MEDIA), UsesSqlite {
  private const val CONFIG_DIR = "/config"
  private const val MUSIC_DIR = "/music"

  private val api = service(8337)

  override val sqliteDatabase = SqliteDatabase("data", "library.db")

  override fun AppScope.declare(cluster: Cluster) {
    val config = ConfigMap("config.yaml", beetsConfig(MUSIC_DIR, CONFIG_DIR).toYaml())
    val beets = Deployment {
      strategy = DeploymentStrategy.RECREATE
      ShareMedia()
      Reaches(Internet.https)
      Container(Images.BEETS) {
        Port(8337)
        GroupWritableCommand("beet web")
        Env { Timezone() }
        Mounts {
          AppData("data") at CONFIG_DIR
          Tmp()
          MediaLibrary("music/library/all") at MUSIC_DIR
          config at CONFIG_DIR
        }
        Memory(typical = 64.Mi, max = 1.Gi)
        StandardProbes(http("/"))
      }
    }
    Service(api, exposing = beets)
  }
}
