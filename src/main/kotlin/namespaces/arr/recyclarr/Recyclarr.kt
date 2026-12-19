package namespaces.arr.recyclarr

import dsl.AppScope
import dsl.config.ConfigMap
import dsl.pod.emptyDir
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.CronJob
import dsl.workloads.Schedule
import namespaces.arr.radarr.Radarr
import namespaces.arr.sonarr.Sonarr
import platform.Cluster
import platform.Namespace
import platform.NasApp
import platform.Variables
import versions.Images

/**
 * Keeps the quality profiles and custom formats of Radarr and Sonarr as declared in
 * `recyclarr.yml`, on top of the TRaSH guides. Reference: https://recyclarr.dev
 */
object Recyclarr : NasApp("recyclarr", Namespace.ARR) {
  private const val CONFIG_DIR = "/config"
  private const val CUSTOM_FORMATS_DIR = "$CONFIG_DIR/custom-formats"

  override fun AppScope.declare(cluster: Cluster) {
    val config = ConfigMap("recyclarr.yml")
    val settings = ConfigMap("settings.yml")
    val radarrFormats = listOf("radarr-castellano.json", "radarr-latino.json").map { ConfigMap(it) }
    val sonarrFormats = listOf("sonarr-castellano.json", "sonarr-latino.json").map { ConfigMap(it) }
    CronJob("sync", Schedule.daily(hour = 5)) {
      Container(Images.RECYCLARR) {
        Args("recyclarr", "sync")
        Env {
          Variables("RADARR_URL" to Radarr.api.url, "SONARR_URL" to Sonarr.api.url)
          SealedSecret(RecyclarrSecret.entries)
        }
        Mounts {
          // State and the cloned guides are rebuilt on every run.
          emptyDir() at CONFIG_DIR
          config at CONFIG_DIR
          settings at CONFIG_DIR
          radarrFormats.forEach { it at "$CUSTOM_FORMATS_DIR/radarr" }
          sonarrFormats.forEach { it at "$CUSTOM_FORMATS_DIR/sonarr" }
        }
      }
    }
  }
}
