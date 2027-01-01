package namespaces.media.beets

import dsl.config.SnakeCase

internal data class BeetsConfig(
    val directory: String,
    val plugins: String,
    val import: Import,
    val paths: Map<String, String>,
    val replace: Map<String, String>,
    val convert: Convert,
    val embedart: Auto,
    val lastgenre: Auto,
    val replaygain: ReplayGain,
    val web: Web,
) : SnakeCase

internal data class Import(
    val copy: Boolean,
    val incremental: Boolean,
    val log: String,
)

internal data class Convert(val maxBitrate: Int, val opts: String, val threads: Int)

internal data class Auto(val auto: Boolean)

internal data class ReplayGain(val auto: Boolean, val command: String)

internal data class Web(val host: String)
