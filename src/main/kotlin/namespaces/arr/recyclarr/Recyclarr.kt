package namespaces.arr.recyclarr

import dsl.AppScope
import dsl.config.ConfigMap
import dsl.config.Verbatim
import dsl.config.toJson
import dsl.config.toYaml
import dsl.pod.emptyDir
import dsl.sealedsecrets.SealedSecret
import dsl.sealedsecrets.SharedSealedEntry
import dsl.workloads.CronJob
import dsl.workloads.Schedule
import namespaces.arr.Servarr
import namespaces.arr.radarr.Radarr
import namespaces.arr.sonarr.Sonarr
import platform.Cluster
import platform.Namespace
import platform.NasApp
import versions.Images

/**
 * Keeps two quality profiles in Radarr and Sonarr: 1080p by default and 4K for hand-picked titles.
 * Spanish is required, Castellano above Latino. TRaSH's own profiles are not used: in Radarr they
 * force language "Original", which rejects Castellano-only releases. Reference:
 * https://recyclarr.dev
 */
object Recyclarr : NasApp("recyclarr", Namespace.ARR) {
  private const val CONFIG_DIR = "/config"
  private const val CASTELLANO_SCORE = 200
  private const val LATINO_SCORE = 100
  private const val JUNK_SCORE = -10000
  private const val UNTIL_SCORE = 10000

  private fun web(resolution: String) =
      Quality("WEB $resolution", listOf("WEBDL-$resolution", "WEBRip-$resolution"))

  private fun bluray(resolution: String) = Quality("Bluray-$resolution")

  /** What Recyclarr needs to know of a Servarr app beyond its name and URL. */
  private class Arr(
      val app: Servarr,
      val apiKey: SharedSealedEntry,
      /** Radarr and Sonarr number their languages differently. */
      castellanoLanguage: Int,
      latinoLanguage: Int,
      val junkFormats: List<String>,
      /** The sources of one resolution, best first. */
      best: (String) -> List<Quality>,
      sd: List<Quality>,
  ) {
    val formatsDir = "$CONFIG_DIR/custom-formats/${app.name}"
    val apiKeyVariable = "${app.name.uppercase()}_API_KEY"
    val languages =
        listOf(
            language("Castellano", castellanoLanguage) to CASTELLANO_SCORE,
            language("Latino", latinoLanguage) to LATINO_SCORE,
        )
    val profiles =
        listOf(
            profile(
                "1080p",
                listOf("1080p", "720p").flatMap { best(it) + Quality("HDTV-$it") } + sd,
            ),
            profile("4K", best("2160p") + best("1080p")),
        )

    val instance
      get() =
          Instance(
              baseUrl = app.api.url,
              apiKey = Verbatim("!env_var $apiKeyVariable"),
              qualityProfiles = profiles,
              customFormats =
                  languages.map { (format, score) -> scored(listOf(format.trashId), score) } +
                      scored(junkFormats, JUNK_SCORE),
          )

    private fun scored(trashIds: List<String>, score: Int) =
        CustomFormatScores(trashIds, profiles.map { ProfileScore(it.name, score) })

    private fun language(name: String, id: Int) =
        CustomFormat(
            "nas-${app.name}-${name.lowercase()}",
            name,
            listOf(Specification("Idioma", "LanguageSpecification", mapOf("value" to id))),
        )

    /** Upgrades until the best quality; only releases in Spanish reach the profile. */
    private fun profile(name: String, qualities: List<Quality>) =
        QualityProfile(
            name,
            Upgrade(qualities.first().name, UNTIL_SCORE),
            qualities,
            minFormatScore = LATINO_SCORE,
        )
  }

  private val radarr =
      Arr(
          Radarr,
          Radarr.apiKey,
          castellanoLanguage = 3,
          latinoLanguage = 37,
          junkFormats =
              listOf(
                  "ed38b889b31be83fda192888e2286d83", // BR-DISK
                  "90a6f9a284dff5103f6346090e6280c8", // LQ
                  "e204b80c87be9497a8a6eaff48f72905", // LQ (Release Title)
                  "b8cd450cbfa689c0259a01d9e29ba3d6", // 3D
                  "0a3f082873eb454bde444150b70253cc", // Extras
                  "bfd8eb01832d646a0a89c4deb46f8564", // Upscaled
              ),
          best = { listOf(bluray(it), web(it)) },
          // Old films often exist in Spanish only on DVD.
          sd = listOf(bluray("576p"), bluray("480p"), web("480p"), Quality("DVD")),
      )

  private val sonarr =
      Arr(
          Sonarr,
          Sonarr.apiKey,
          castellanoLanguage = 3,
          latinoLanguage = 34,
          junkFormats =
              listOf(
                  "85c61753df5da1fb2aab6f2a47426b09", // BR-DISK
                  "9c11cd3f07101cdba90a2d81cf0e56b4", // LQ
                  "e2315f990da2e2cbfc9fa5b7a6fcfe48", // LQ (Release Title)
                  "fbcb31d8dabd2a319072b84fc0b7249c", // Extras
                  "23297a736ca77c0fc8e70f8edd7ee56c", // Upscaled
              ),
          best = { listOf(web(it), bluray(it)) },
          // Old shows often exist in Spanish only in SD.
          sd = listOf(web("480p"), bluray("480p"), Quality("DVD"), Quality("SDTV")),
      )

  override fun AppScope.declare(cluster: Cluster) {
    val apps = listOf(radarr, sonarr)
    val config =
        ConfigMap(
            "recyclarr.yml",
            RecyclarrConfig(
                    radarr = mapOf(Radarr.name to radarr.instance),
                    sonarr = mapOf(Sonarr.name to sonarr.instance),
                )
                .toYaml(),
        )
    val settings =
        ConfigMap(
            "settings.yml",
            RecyclarrSettings(apps.map { ResourceProvider(it.app.name, it.formatsDir) }).toYaml(),
        )
    val apiKeys = apps.map { it.apiKeyVariable to SealedSecret(it.apiKey) }
    val formats = apps.flatMap { arr ->
      arr.languages.map { (format, _) ->
        ConfigMap("${format.trashId}.json", format.toJson()) to arr.formatsDir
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
