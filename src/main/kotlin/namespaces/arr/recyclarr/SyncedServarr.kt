package namespaces.arr.recyclarr

import dsl.config.Verbatim
import dsl.sealedsecrets.SharedSealedEntry
import namespaces.arr.Servarr

/**
 * A Servarr app as Recyclarr keeps it: a 1080p and a 4K profile, each upgrading until its best
 * quality and reachable only by releases in a [ReleaseLanguage].
 */
internal class SyncedServarr(
    val app: Servarr,
    val apiKey: SharedSealedEntry,
    languageId: (ReleaseLanguage) -> Int,
    junkId: (JunkFormat) -> String?,
    /** The sources of one resolution, best first. */
    best: (String) -> List<Quality>,
    standardDefinition: List<Quality>,
) {
  val formatsDir = "$CUSTOM_FORMATS_DIR/${app.name}"
  val apiKeyVariable = "${app.name.uppercase()}_API_KEY"

  val languageFormats =
      ReleaseLanguage.entries.associateWith { language ->
        CustomFormat(
            "nas-${app.name}-${language.name.lowercase().replace('_', '-')}",
            language.displayName,
            listOf(
                Specification(
                    "Language",
                    "LanguageSpecification",
                    mapOf("value" to languageId(language)),
                )
            ),
        )
      }

  private val profiles =
      listOf(
          profile(
              "1080p",
              listOf("1080p", "720p").flatMap { best(it) + Quality("HDTV-$it") } +
                  standardDefinition,
          ),
          profile("4K", best("2160p") + best("1080p")),
      )

  private val junkFormats = JunkFormat.entries.mapNotNull(junkId)

  val instance
    get() =
        Instance(
            baseUrl = app.api.url,
            apiKey = Verbatim("!env_var $apiKeyVariable"),
            qualityProfiles = profiles,
            customFormats =
                languageFormats.map { (language, format) ->
                  scored(listOf(format.trashId), language.score)
                } + scored(junkFormats, JUNK_SCORE),
        )

  private fun scored(trashIds: List<String>, score: Int) =
      CustomFormatScores(trashIds, profiles.map { ProfileScore(it.name, score) })

  private fun profile(name: String, qualities: List<Quality>) =
      QualityProfile(
          name,
          Upgrade(qualities.first().name, UNTIL_SCORE),
          qualities,
          minFormatScore = ReleaseLanguage.entries.minOf { it.score },
      )

  companion object {
    const val CONFIG_DIR = "/config"
    private const val CUSTOM_FORMATS_DIR = "$CONFIG_DIR/custom-formats"
    private const val JUNK_SCORE = -10000
    private const val UNTIL_SCORE = 10000

    fun web(resolution: String) =
        Quality("WEB $resolution", listOf("WEBDL-$resolution", "WEBRip-$resolution"))

    fun bluray(resolution: String) = Quality("Bluray-$resolution")
  }
}
