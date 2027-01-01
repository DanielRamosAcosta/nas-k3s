package namespaces.communications.matrix

import dsl.config.SnakeCase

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
    val address: String,
    val hostname: String,
    val asToken: String,
    val hsToken: String,
)

internal data class BridgeDatabase(val uri: String)

internal data class BridgeSettings(val permissions: Map<String, String>)

internal data class Backfill(
    val enabled: Boolean,
    val maxInitialMessages: Int,
    val maxCatchupMessages: Int,
)

internal data class Encryption(
    val allow: Boolean,
    val default: Boolean,
    val appservice: Boolean,
    val msc4190: Boolean,
    val pickleKey: String,
)

internal data class Network(val historySync: HistorySync)

internal data class HistorySync(val requestFullSync: Boolean, val fullSyncConfig: FullSyncConfig)

internal data class FullSyncConfig(val daysLimit: Int)

internal data class Logging(val writers: List<LogWriter>)

internal data class LogWriter(val type: String, val format: String)
