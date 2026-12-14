package namespaces.media.beets

import dsl.config.SnakeCase

/**
 * The subset of beets' `config.yaml` we set; every other option keeps beets' default. Reference:
 * https://beets.readthedocs.io/en/stable/reference/config.html
 */
internal data class BeetsConfig(
    /** The library: where imported music is copied or moved to. */
    val directory: String,
    /** Space-separated. */
    val plugins: String,
    val import: Import,
    /** Path formats, by query: the first matching one names an item's file. */
    val paths: Map<String, String>,
    /** Characters to replace in file names, by regular expression. */
    val replace: Map<String, String>,
    val convert: Convert,
    val embedart: Auto,
    val lastgenre: Auto,
    val replaygain: ReplayGain,
    val web: Web,
) : SnakeCase

internal data class Import(
    /** Off: files are moved into the library, not copied. */
    val copy: Boolean,
    /** Skips the directories imported before. */
    val incremental: Boolean,
    val log: String,
)

internal data class Convert(val maxBitrate: Int, val opts: String, val threads: Int)

/** Off: the plugin runs on demand only, not on every import. */
internal data class Auto(val auto: Boolean)

internal data class ReplayGain(val auto: Boolean, val command: String)

internal data class Web(val host: String)
