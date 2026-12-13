package namespaces.media.invidious

import dsl.networking.ServiceRef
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
        invidiousCompanion =
            listOf(InvidiousCompanion(privateUrl = "${companion.clusterUrl()}/companion")),
        invidiousCompanionKey = templateVar(InvidiousSecret.INVIDIOUS_COMPANION_KEY),
        registrationEnabled = false,
        admins = listOf("dani"),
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
