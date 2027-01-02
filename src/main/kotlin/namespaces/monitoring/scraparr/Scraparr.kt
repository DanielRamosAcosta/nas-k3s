package namespaces.monitoring.scraparr

import dsl.AppScope
import dsl.networking.Reaches
import dsl.pod.ContainerScope
import dsl.pod.Gi
import dsl.pod.Memory
import dsl.pod.Mi
import dsl.pod.PodScope
import dsl.pod.http
import dsl.sealedsecrets.SealedSecret
import namespaces.arr.lidarr.Lidarr
import namespaces.arr.radarr.Radarr
import namespaces.arr.sonarr.Sonarr
import namespaces.media.jellyfin.Jellyfin
import platform.Exporter
import platform.Variables
import versions.Images

object Scraparr : Exporter("scraparr", Images.SCRAPARR, port = 7100, probe = http("/metrics")) {
  private const val INTERVAL_SECONDS = 300

  override fun PodScope.pod() {
    Reaches(Radarr.api, Sonarr.api, Lidarr.api, Jellyfin.api)
  }

  override fun AppScope.configure(): ContainerScope.() -> Unit {
    val apiKeys =
        listOf(Radarr, Sonarr, Lidarr).map {
          "${it.name.uppercase()}_API_KEY" to SealedSecret(it.apiKey)
        }
    return {
      Memory(typical = 384.Mi, max = 2.Gi)
      Env {
        Variables(
            "JELLYFIN_URL" to Jellyfin.api.url,
            "JELLYFIN_INTERVAL" to INTERVAL_SECONDS,
            "RADARR_URL" to Radarr.api.url,
            "RADARR_INTERVAL" to INTERVAL_SECONDS,
            "SONARR_URL" to Sonarr.api.url,
            "SONARR_INTERVAL" to INTERVAL_SECONDS,
            "LIDARR_URL" to Lidarr.api.url,
            "LIDARR_INTERVAL" to INTERVAL_SECONDS,
        )
        SealedSecret(ScraparrSecret.entries)
        apiKeys.forEach { (variable, key) -> variable from key }
      }
    }
  }
}
