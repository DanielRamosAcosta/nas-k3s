package namespaces.monitoring.scraparr

import dsl.RootScope
import dsl.config.ConfigMap
import dsl.networking.ServiceRef
import dsl.pod.http
import dsl.pod.probe
import dsl.sealedsecrets.SealedSecret
import platform.ConfigMap
import platform.Exporter

private const val INTERVAL_SECONDS = 300

context(_: RootScope)
fun Scraparr(
    image: String,
    jellyfin: ServiceRef,
    radarr: ServiceRef,
    sonarr: ServiceRef,
    lidarr: ServiceRef,
) =
    Exporter("arr", image, port = 7100, name = "scraparr", probe = http("/metrics")) {
      Env {
        ConfigMap(
            "JELLYFIN_URL" to jellyfin.clusterUrl(),
            "JELLYFIN_INTERVAL" to INTERVAL_SECONDS,
            "RADARR_URL" to radarr.clusterUrl(),
            "RADARR_INTERVAL" to INTERVAL_SECONDS,
            "SONARR_URL" to sonarr.clusterUrl(),
            "SONARR_INTERVAL" to INTERVAL_SECONDS,
            "LIDARR_URL" to lidarr.clusterUrl(),
            "LIDARR_INTERVAL" to INTERVAL_SECONDS,
            "LIDARR_DETAILED" to false,
        )
        SealedSecret(Secrets.scraparr)
      }
    }
