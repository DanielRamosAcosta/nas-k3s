package namespaces.media.invidious

import dsl.networking.ServiceRef
import namespaces.auth.authelia.AutheliaUser
import namespaces.databases.DatabaseLogin
import platform.PublicHost
import platform.templateVar

internal fun invidiousConfig(
    database: DatabaseLogin,
    passwordVariable: String,
    host: PublicHost,
    companion: ServiceRef,
) =
    InvidiousConfig(
        db =
            Db(
                host = database.host,
                port = database.port,
                dbname = database.name,
                user = database.username,
                password = templateVar(passwordVariable),
            ),
        checkTables = true,
        domain = host.name,
        httpsOnly = true,
        hmacKey = templateVar(InvidiousSecret.HMAC_KEY),
        invidiousCompanion = listOf(InvidiousCompanion(privateUrl = "${companion.url}/companion")),
        invidiousCompanionKey = templateVar(InvidiousSecret.INVIDIOUS_COMPANION_KEY),
        // Every pass requests the RSS feed of all ~1,300 channels: at the default 30m YouTube stops
        // serving them for hours every day, apparently because of a daily quota.
        channelRefreshInterval = "2h",
        registrationEnabled = false,
        admins = listOf(AutheliaUser.DANI.username),
        defaultUserPreferences =
            UserPreferences(
                locale = "es",
                region = "ES",
                captions = listOf("Spanish", "Spanish (Latin America)", "English"),
                autoplay = true,
                `continue` = true,
                savePlayerPos = true,
            ),
    )
