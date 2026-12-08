package namespaces.media.immich

/**
 * The subset of Immich's configuration we set; every other option keeps Immich's default.
 * Reference: https://docs.immich.app/install/config-file
 */
internal data class ImmichConfig(
    val backup: Backup,
    /** Files uploads following the storage template instead of by upload date. */
    val storageTemplate: Toggle,
    /** Username and password login; off so that login goes through OAuth only. */
    val passwordLogin: Toggle,
    val oauth: OAuth,
    val machineLearning: MachineLearning,
    val notifications: Notifications,
    val server: Server,
)

internal data class Toggle(val enabled: Boolean)

/** [database]: Immich's own database dumps; Postgres backs up every database already. */
internal data class Backup(val database: Toggle)

internal data class OAuth(
    val enabled: Boolean,
    /** Creates the Immich user on its first OAuth login. */
    val autoRegister: Boolean,
    val buttonText: String,
    /** Despite the name, the URL of the provider's discovery document. */
    val issuerUrl: String,
    val clientId: String,
    val clientSecret: String,
)

/** [urls]: machine learning servers, tried in order. */
internal data class MachineLearning(val enabled: Boolean, val urls: List<String>)

internal data class Notifications(val smtp: Smtp)

internal data class Smtp(
    val enabled: Boolean,
    val from: String,
    val replyTo: String,
    val transport: SmtpTransport,
)

internal data class SmtpTransport(
    val host: String,
    val port: Int,
    val username: String,
    val password: String,
)

/** [externalDomain]: public URL used in shared links and emails. */
internal data class Server(val externalDomain: String)
