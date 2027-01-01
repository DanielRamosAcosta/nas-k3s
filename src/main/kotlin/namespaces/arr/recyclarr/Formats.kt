package namespaces.arr.recyclarr

private const val FOREIGN =
    "rus|russian|jap|jpn|japanese|kor|korean|chi|chinese|fre|french|ger|german|ita|italian"

/** [onlySubtitles] finds the titles whose subtitles Radarr and Sonarr take for the audio. */
internal enum class ReleaseLanguage(
    val displayName: String,
    val radarrId: Int,
    val sonarrId: Int,
    val score: Int,
    val onlySubtitles: String? = null,
) {
  SPANISH(
      "Spanish",
      radarrId = 3,
      sonarrId = 3,
      score = 2000,
      onlySubtitles =
          """\bVOSE\b|\bsub(s|t|titulad[oa]s?|t[ií]tulos)?[ ._-]+(esp|español|spa|spanish|castellano)\b""",
  ),
  SPANISH_LATINO("Spanish (Latino)", radarrId = 37, sonarrId = 34, score = 1000),
  ENGLISH(
      "English",
      radarrId = 1,
      sonarrId = 1,
      score = 500,
      onlySubtitles = """\b($FOREIGN)\W*[(\[]eng(lish)?[ ._-]+subs?\b""",
  ),
}

internal enum class ReleaseResolution(val lines: Int, val score: Int) {
  UHD(2160, score = 300),
  FULL_HD(1080, score = 200),
  HD(720, score = 100),
}

internal enum class JunkFormat(val radarrId: String, val sonarrId: String?) {
  BR_DISK("ed38b889b31be83fda192888e2286d83", "85c61753df5da1fb2aab6f2a47426b09"),
  LOW_QUALITY("90a6f9a284dff5103f6346090e6280c8", "9c11cd3f07101cdba90a2d81cf0e56b4"),
  LOW_QUALITY_RELEASE_TITLE("e204b80c87be9497a8a6eaff48f72905", "e2315f990da2e2cbfc9fa5b7a6fcfe48"),
  THREE_D("b8cd450cbfa689c0259a01d9e29ba3d6", sonarrId = null),
  EXTRAS("0a3f082873eb454bde444150b70253cc", "fbcb31d8dabd2a319072b84fc0b7249c"),
  UPSCALED("bfd8eb01832d646a0a89c4deb46f8564", "23297a736ca77c0fc8e70f8edd7ee56c"),
}
