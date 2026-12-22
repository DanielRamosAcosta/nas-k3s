package namespaces.media.invidious

import dsl.config.SnakeCase

/**
 * The subset of Invidious' configuration we set; every other option keeps Invidious' default.
 * Reference: https://github.com/iv-org/invidious/blob/master/config/config.example.yml
 */
internal data class InvidiousConfig(
    val db: Db,
    /** Creates or migrates the database tables on startup. */
    val checkTables: Boolean,
    /** Public domain, used to build absolute links behind the reverse proxy. */
    val domain: String,
    val httpsOnly: Boolean,
    val hmacKey: String,
    val invidiousCompanion: List<InvidiousCompanion>,
    /** Shared with the companion; must not be the same as [hmacKey]. */
    val invidiousCompanionKey: String,
    /** Pause between two passes over every subscribed channel, e.g. `1h30m`. */
    val channelRefreshInterval: String,
    val registrationEnabled: Boolean,
    val admins: List<String>,
    val defaultUserPreferences: UserPreferences,
) : SnakeCase

internal data class Db(
    val host: String,
    val port: Int,
    val dbname: String,
    val user: String,
    val password: String,
)

/** [privateUrl]: internal URL Invidious uses to talk to the companion. */
internal data class InvidiousCompanion(val privateUrl: String)

internal data class UserPreferences(
    val locale: String,
    val region: String,
    val captions: List<String>,
    val autoplay: Boolean,
    val `continue`: Boolean,
    val savePlayerPos: Boolean,
)
