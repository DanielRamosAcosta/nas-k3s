package namespaces.media.beets

internal fun beetsConfig(musicDir: String, configDir: String) =
    BeetsConfig(
        directory = musicDir,
        plugins =
            listOf(
                    "musicbrainz",
                    "fetchart",
                    "embedart",
                    "convert",
                    "scrub",
                    "replaygain",
                    "lastgenre",
                    "chroma",
                    "web",
                    "missing",
                )
                .joinToString(" "),
        import = Import(copy = false, incremental = true, log = "$configDir/beet.log"),
        paths =
            mapOf(
                "default" to "$albumartist/Album/$album ($year)/$track",
                "albumtype:single" to "$albumartist/Single/$album ($year)/$track",
                "singleton" to "$albumartist/Single/$album ($year)/$track",
                "comp" to "$albumartist/$albumtype/$album ($year)/$track",
            ),
        // Characters some file systems or clients reject, and the accents of the Latin-1 vowels.
        replace =
            mapOf(
                """[<>:"\?\*\|]""" to "_",
                """[\x00-\x1f]""" to "_",
                """[\xE2-\xE6]""" to "a",
                """[\xE8-\xEB]""" to "e",
                """[\xEC-\xEF]""" to "i",
                """[\xF2-\xF6]""" to "o",
                """[\xF8]""" to "o",
                """\.$""" to "_",
                """\s+$""" to "",
                """^\.""" to "_",
            ),
        convert = Convert(maxBitrate = 320, opts = "-ab 320k -ac 2 -ar 48000", threads = 1),
        embedart = Auto(false),
        lastgenre = Auto(false),
        replaygain = ReplayGain(auto = false, command = "mp3gain"),
        web = Web(host = "0.0.0.0"),
    )

/** A beets template field, `$name`. */
private fun field(name: String) = "$$name"

private val albumartist = field("albumartist")
private val albumtype = field("albumtype")
private val album = field("album")
private val year = field("year")

/** The file name of a track. */
private val track = "$albumartist - $album - ${field("track")} - ${field("title")}"
