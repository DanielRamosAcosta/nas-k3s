package namespaces.arr.recyclarr

import dsl.AppScope
import dsl.config.ConfigMap
import dsl.config.toJson
import dsl.config.toYaml
import dsl.pod.emptyDir
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.CronJob
import dsl.workloads.Schedule
import namespaces.arr.recyclarr.SyncedServarr.Companion.CONFIG_DIR
import platform.Cluster
import platform.Namespace
import platform.NasApp
import versions.Images

/**
 * Keeps two quality profiles in Radarr and Sonarr: 1080p by default and 4K for hand-picked titles,
 * in Spanish, else Latino, else English, whatever the quality: all qualities rank as one, so that
 * the custom format scores decide. TRaSH's own profiles are not used: in Radarr they force language
 * "Original", which rejects Spanish-only releases. Reference: https://recyclarr.dev
 */
object Recyclarr : NasApp("recyclarr", Namespace.ARR) {
  override fun AppScope.declare(cluster: Cluster) {
    val config = ConfigMap("recyclarr.yml", recyclarrConfig.toYaml())
    val settings = ConfigMap("settings.yml", recyclarrSettings.toYaml())
    val apiKeys = syncedApps.map { it.app.apiKeyVariable to SealedSecret(it.app.apiKey) }
    val formats = syncedApps.flatMap { app ->
      app.formats.map { format ->
        ConfigMap("${format.trashId}.json", format.toJson()) to app.formatsDir
      }
    }
    CronJob("sync", Schedule.daily(hour = 5)) {
      Container(Images.RECYCLARR) {
        Args("recyclarr", "sync")
        Env { apiKeys.forEach { (variable, key) -> variable from key } }
        Mounts {
          // State and the cloned guides are rebuilt on every run.
          emptyDir() at CONFIG_DIR
          config at CONFIG_DIR
          settings at CONFIG_DIR
          formats.forEach { (format, dir) -> format at dir }
        }
      }
    }
  }
}
