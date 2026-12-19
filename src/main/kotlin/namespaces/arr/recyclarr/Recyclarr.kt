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
 * in Spanish only. TRaSH's own profiles are not used: in Radarr they force language "Original",
 * which rejects Spanish-only releases. Reference: https://recyclarr.dev
 */
object Recyclarr : NasApp("recyclarr", Namespace.ARR) {
  override fun AppScope.declare(cluster: Cluster) {
    val apps = listOf(radarrSync, sonarrSync)
    val config =
        ConfigMap(
            "recyclarr.yml",
            RecyclarrConfig(
                    radarr = mapOf(radarrSync.app.name to radarrSync.instance),
                    sonarr = mapOf(sonarrSync.app.name to sonarrSync.instance),
                )
                .toYaml(),
        )
    val settings =
        ConfigMap(
            "settings.yml",
            RecyclarrSettings(apps.map { ResourceProvider(it.app.name, it.formatsDir) }).toYaml(),
        )
    val apiKeys = apps.map { it.apiKeyVariable to SealedSecret(it.apiKey) }
    val formats = apps.flatMap { app ->
      app.languageFormats.values.map { format ->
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
