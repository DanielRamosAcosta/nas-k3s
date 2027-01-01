import namespaces.arr.recyclarr.ReleaseLanguage
import namespaces.arr.recyclarr.ReleaseLanguage.ENGLISH
import namespaces.arr.recyclarr.ReleaseLanguage.SPANISH
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ReleaseLanguageTest {
  @Test
  fun `a language that is only in the subtitles does not count`() {
    assertOnlySubtitles(
        SPANISH,
        "Chernobyl S01 PROPER 1080p VOSE AMZN WEB-DL DDP5 1 x264-RZTO[TGx]",
    )
    assertOnlySubtitles(SPANISH, "Vikings.S02E01.HDTV.Subtitulado.Esp.SC.avi")
    assertOnlySubtitles(
        SPANISH,
        "Cyberpunk: Edgerunners S02 1080p NF WEB-DL DUAL DD+ 5.1 SUBS Spanish",
    )
    assertOnlySubtitles(ENGLISH, "Moskva Slezam Ne Verit (1980) - 1080p x265 HEVC - RUS (ENG SUBS)")
  }

  @Test
  fun `a language that is also in the audio does`() {
    for (title in
        listOf(
            "Westworld.4x01.Los.presagios.(Spanish.English.Subs).WEB-DL.1080p.x265-EAC3.mkv",
            "Million Dollar Baby (2004).HEVC BDrip 1080p (Spanish-English+Subt).mkv",
            "La Momia 3 [MicroHD 1080p][DTS 5.1 Castellano-AC3 5.1 Ingles+Subs][ES-EN]",
            "Solo asesinatos en el edificio S06E02 1080p Dual ESP-ENG DDP5.1 Subs H264.mkv",
            "Stealth.2005.BluRay.1080p.AC3.iTA.ENG.Subs.x264-BJL",
            "The Italian Job (2003) 1080p BluRay (Eng Subs)",
        )) {
      assertEquals(
          emptyList<ReleaseLanguage>(),
          ReleaseLanguage.entries.filter { it.isOnlyInSubtitles(title) },
          title,
      )
    }
  }

  private fun assertOnlySubtitles(language: ReleaseLanguage, title: String) =
      assertEquals(listOf(language), ReleaseLanguage.entries.filter { it.isOnlyInSubtitles(title) })

  private fun ReleaseLanguage.isOnlyInSubtitles(title: String) =
      onlySubtitles?.let { Regex(it, RegexOption.IGNORE_CASE).containsMatchIn(title) } ?: false
}
