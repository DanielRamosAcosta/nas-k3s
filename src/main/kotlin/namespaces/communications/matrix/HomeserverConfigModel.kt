package namespaces.communications.matrix

import com.fasterxml.jackson.annotation.JsonProperty
import dsl.config.SnakeCase

internal data class HomeserverConfig(
    /** The domain of the Matrix IDs, `@user:<serverName>`: it can never change. */
    val serverName: String,
    val publicBaseurl: String,
    val signingKeyPath: String,
    val mediaStorePath: String,
    val listeners: List<Listener>,
    val database: Database,
    val macaroonSecretKeyPath: String,
    val reportStats: Boolean,
    val suppressKeyServerWarning: Boolean,
    val enableMetrics: Boolean,
    val appServiceConfigFiles: List<String>,
    val experimentalFeatures: ExperimentalFeatures,
    val rcJoins: JoinLimits,
    val rcInvites: InviteLimits,
    val rcMessage: RateLimit,
    val passwordConfig: PasswordConfig,
    val matrixAuthenticationService: MasIntegration,
) : SnakeCase

internal data class Listener(
    val port: Int,
    val type: String,
    @get:JsonProperty("x_forwarded") val xForwarded: Boolean? = null,
    val bindAddresses: List<String>? = null,
    val resources: List<ListenerResources>? = null,
)

internal data class ListenerResources(val names: List<String>)

internal data class Database(val name: String, val txnLimit: Int, val args: DatabaseArgs)

internal data class DatabaseArgs(val user: String, val host: String, val database: String)

internal data class ExperimentalFeatures(
    val msc3202TransactionExtensions: Boolean,
    val msc2409ToDeviceMessagesEnabled: Boolean,
)

internal data class JoinLimits(val local: RateLimit, val remote: RateLimit)

internal data class InviteLimits(val perRoom: RateLimit, val perUser: RateLimit)

internal data class RateLimit(val perSecond: Int, val burstCount: Int)

internal data class PasswordConfig(val enabled: Boolean)

internal data class MasIntegration(
    val enabled: Boolean,
    val endpoint: String,
    val secretPath: String,
)
