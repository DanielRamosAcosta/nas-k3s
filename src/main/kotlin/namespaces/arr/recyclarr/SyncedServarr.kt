package namespaces.arr.recyclarr

import dsl.config.Verbatim
import namespaces.arr.MediaServarr

internal class SyncedServarr(
    val app: MediaServarr,
    languageId: (ReleaseLanguage) -> Int,
    junkId: (JunkFormat) -> String?,
    sources: (String) -> List<String>,
    standardDefinition: List<String>,
) {
  val formatsDir = "$CUSTOM_FORMATS_DIR/${app.name}"

  private val languageFormats =
      ReleaseLanguage.entries.associateWith { language ->
        CustomFormat(
            "nas-${app.name}-${language.name.lowercase().replace('_', '-')}",
            language.displayName,
            ReleaseLanguage.entries
                .filter { it <= language }
                .map {
                  Specification(
                      it.displayName,
                      "LanguageSpecification",
                      mapOf("value" to languageId(it)),
                      negate = it != language,
                  )
                } +
                listOfNotNull(
                    language.onlySubtitles?.let {
                      Specification(
                          "Only subtitles",
                          "ReleaseTitleSpecification",
                          mapOf("value" to it),
                          negate = true,
                      )
                    }
                ),
        )
      }

  private val resolutionFormats =
      ReleaseResolution.entries.associateWith { resolution ->
        val name = "${resolution.lines}p"
        CustomFormat(
            "nas-${app.name}-$name",
            name,
            listOf(
                Specification(
                    name,
                    "ResolutionSpecification",
                    mapOf("value" to resolution.lines),
                )
            ),
        )
      }

  val formats = languageFormats.values + resolutionFormats.values

  private val upTo1080p =
      listOf("1080p", "720p").flatMap { sources(it) + "HDTV-$it" } + standardDefinition

  private val profiles =
      listOf(
          profile("1080p", upTo1080p),
          profile("4K", sources("2160p") + upTo1080p),
      )

  private val junkFormats = JunkFormat.entries.mapNotNull(junkId)

  val instance
    get() =
        Instance(
            baseUrl = app.api.url,
            apiKey = Verbatim("!env_var ${app.apiKeyVariable}"),
            qualityProfiles = profiles,
            customFormats =
                languageFormats.map { (language, format) ->
                  scored(listOf(format.trashId), language.score)
                } +
                    resolutionFormats.map { (resolution, format) ->
                      scored(listOf(format.trashId), resolution.score)
                    } +
                    scored(junkFormats, JUNK_SCORE),
        )

  private fun scored(trashIds: List<String>, score: Int) =
      CustomFormatScores(trashIds, profiles.map { ProfileScore(it.name, score) })

  private fun profile(name: String, qualities: List<String>) =
      QualityProfile(
          name,
          Upgrade(ANY_QUALITY, UNTIL_SCORE),
          listOf(Quality(ANY_QUALITY, qualities)),
          minFormatScore = ReleaseLanguage.entries.minOf { it.score },
      )

  companion object {
    const val CONFIG_DIR = "/config"
    private const val CUSTOM_FORMATS_DIR = "$CONFIG_DIR/custom-formats"
    private const val ANY_QUALITY = "Any"
    private const val JUNK_SCORE = -10000
    private const val UNTIL_SCORE = 10000

    fun web(resolution: String) = listOf("WEBDL-$resolution", "WEBRip-$resolution")

    fun bluray(resolution: String) = listOf("Bluray-$resolution")
  }
}
