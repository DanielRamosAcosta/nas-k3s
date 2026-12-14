package namespaces.communications.matrix

import com.fasterxml.jackson.annotation.JsonProperty
import dsl.config.SnakeCase

/**
 * The subset of Synapse's `homeserver.yaml` we set; every other option keeps Synapse's default.
 * Reference:
 * https://element-hq.github.io/synapse/latest/usage/configuration/config_documentation.html
 */
internal data class HomeserverConfig(
    /** The domain of the Matrix IDs, `@user:<serverName>`: it can never change. */
    val serverName: String,
    val publicBaseurl: String,
    val signingKeyPath: String,
    val mediaStorePath: String,
    val listeners: List<Listener>,
    val database: Database,
    val macaroonSecretKeyPath: String,
    val registrationSharedSecretPath: String,
    val reportStats: Boolean,
    /** Silences the warning about trusting matrix.org as the only key server. */
    val suppressKeyServerWarning: Boolean,
    val enableMetrics: Boolean,
    val appServiceConfigFiles: List<String>,
    val experimentalFeatures: ExperimentalFeatures,
    val rcJoins: JoinLimits,
    val rcInvites: InviteLimits,
    val rcMessage: RateLimit,
    val passwordConfig: PasswordConfig,
    val oidcProviders: List<OidcProviderConfig>,
) : SnakeCase

internal data class Listener(
    val port: Int,
    val type: String,
    /** Trusts X-Forwarded-For, as it sits behind Traefik. */
    @get:JsonProperty("x_forwarded") val xForwarded: Boolean? = null,
    val bindAddresses: List<String>? = null,
    val resources: List<ListenerResources>? = null,
)

internal data class ListenerResources(val names: List<String>)

/** The password comes from the libpq `PGPASSWORD` variable. */
internal data class Database(val name: String, val txnLimit: Int, val args: DatabaseArgs)

internal data class DatabaseArgs(val user: String, val host: String, val database: String)

internal data class ExperimentalFeatures(
    val msc3202TransactionExtensions: Boolean,
    val msc2409ToDeviceMessagesEnabled: Boolean,
)

internal data class JoinLimits(val local: RateLimit, val remote: RateLimit)

internal data class InviteLimits(val perRoom: RateLimit, val perUser: RateLimit)

internal data class RateLimit(val perSecond: Int, val burstCount: Int)

/** Off: users log in through the OIDC provider only. */
internal data class PasswordConfig(val enabled: Boolean)

internal data class OidcProviderConfig(
    val idpId: String,
    val idpName: String,
    val issuer: String,
    val clientId: String,
    val clientSecretPath: String,
    val scopes: List<String>,
    /** Links an OIDC login to the existing user of the same localpart. */
    val allowExistingUsers: Boolean,
    val userProfileMethod: String,
    val userMappingProvider: UserMappingProvider,
)

internal data class UserMappingProvider(val config: UserMapping)

/** Jinja2 templates over the OIDC userinfo. */
internal data class UserMapping(
    val localpartTemplate: String,
    val displayNameTemplate: String,
    val emailTemplate: String,
)
