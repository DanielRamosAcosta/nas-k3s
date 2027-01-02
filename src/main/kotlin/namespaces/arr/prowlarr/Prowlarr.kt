package namespaces.arr.prowlarr

import dsl.AppScope
import dsl.config.ConfigMap
import dsl.networking.Reaches
import dsl.pod.Memory
import dsl.pod.Mi
import dsl.pod.PodScope
import namespaces.arr.Servarr
import namespaces.arr.radarr.Radarr
import namespaces.arr.sonarr.Sonarr
import namespaces.databases.postgres.PostgresUser
import platform.AppData
import versions.Images

object Prowlarr :
    Servarr(
        "prowlarr",
        Images.PROWLARR,
        port = 9696,
        PostgresUser.PROWLARR,
        ProwlarrSecret.API_KEY,
    ) {
  override fun AppScope.extra(): PodScope.() -> Unit {
    val definitions = ConfigMap("torrentio.yml")
    return {
      // It writes its indexers into both.
      Reaches(Radarr.api, Sonarr.api)
      InitContainer("install-definitions", Images.BUSYBOX) {
        Command(
            "sh",
            "-c",
            "mkdir -p /config/Definitions/Custom && cp /src/torrentio.yml /config/Definitions/Custom/torrentio.yml",
        )
        Mounts {
          AppData() at "/config"
          definitions at "/src"
        }
        Memory(typical = 32.Mi, max = 256.Mi)
      }
    }
  }
}
