package namespaces.media.invidious

import dsl.config.SnakeCase

internal data class InvidiousConfig(
    val db: Db,
    val checkTables: Boolean,
    val domain: String,
    val httpsOnly: Boolean,
    val hmacKey: String,
    val invidiousCompanion: List<InvidiousCompanion>,
    val invidiousCompanionKey: String,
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

internal data class InvidiousCompanion(val privateUrl: String)

internal data class UserPreferences(
    val locale: String,
    val region: String,
    val captions: List<String>,
    val autoplay: Boolean,
    val `continue`: Boolean,
    val savePlayerPos: Boolean,
)
