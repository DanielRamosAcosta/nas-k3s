package namespaces.communications.matrix

import dsl.config.SnakeCase

/**
 * The subset of mautrix-whatsapp's `config.yaml` we set; every other option keeps the bridge's
 * default. Reference: https://docs.mau.fi/bridges/go/setup.html
 */
internal data class BridgeConfig(
    val homeserver: BridgeHomeserver,
    val appservice: BridgeAppservice,
    val database: BridgeDatabase,
    val bridge: BridgeSettings,
    val backfill: Backfill,
    val encryption: Encryption,
    val network: Network,
    val logging: Logging,
) : SnakeCase

internal data class BridgeHomeserver(val address: String, val domain: String)

internal data class BridgeAppservice(
    /** Where Synapse reaches the bridge, as in its registration. */
    val address: String,
    val hostname: String,
    val asToken: String,
    val hsToken: String,
)

internal data class BridgeDatabase(val uri: String)

/** Who may use the bridge, by Matrix ID. */
internal data class BridgeSettings(val permissions: Map<String, String>)

/** Copies the WhatsApp history into the portal rooms. */
internal data class Backfill(
    val enabled: Boolean,
    val maxInitialMessages: Int,
    val maxCatchupMessages: Int,
)

/** End-to-bridge encryption. */
internal data class Encryption(
    val allow: Boolean,
    val default: Boolean,
    /** Through the appservice transactions, since appservice users can no longer /sync. */
    val appservice: Boolean,
    /** Creates the bot's device without the appservice login, which MAS does not offer. */
    val msc4190: Boolean,
    /** Encrypts the bridge's own Olm sessions in the database. */
    val pickleKey: String,
)

internal data class Network(val historySync: HistorySync)

internal data class HistorySync(val requestFullSync: Boolean, val fullSyncConfig: FullSyncConfig)

internal data class FullSyncConfig(val daysLimit: Int)

internal data class Logging(val writers: List<LogWriter>)

internal data class LogWriter(val type: String, val format: String)
