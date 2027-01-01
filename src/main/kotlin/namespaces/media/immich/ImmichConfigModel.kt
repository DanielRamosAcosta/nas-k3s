package namespaces.media.immich

internal data class ImmichConfig(
    val backup: Backup,
    val storageTemplate: Toggle,
    val passwordLogin: Toggle,
    /** Passkey login, on by default; off because it would bypass Authelia. */
    val passkey: Toggle,
    val oauth: OAuth,
    val notifications: Notifications,
    val server: Server,
)

internal data class Toggle(val enabled: Boolean)

internal data class Backup(val database: Toggle)

internal data class OAuth(
    val enabled: Boolean,
    val buttonText: String,
    val issuerUrl: String,
    val clientId: String,
    val clientSecret: String,
)

internal data class Notifications(val smtp: Smtp)

internal data class Smtp(
    val enabled: Boolean,
    val from: String,
    val replyTo: String,
    val transport: SmtpTransport,
)

internal data class SmtpTransport(val host: String, val ignoreCert: Boolean)

internal data class Server(val externalDomain: String)
