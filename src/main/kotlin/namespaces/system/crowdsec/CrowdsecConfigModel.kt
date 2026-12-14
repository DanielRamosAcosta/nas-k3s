package namespaces.system.crowdsec

import dsl.config.SnakeCase

/**
 * The subset of CrowdSec's configuration we override in `config.yaml.local`, merged over the
 * image's `config.yaml`. Reference:
 * https://docs.crowdsec.net/docs/next/configuration/crowdsec_configuration
 */
internal data class CrowdsecConfig(val api: Api, val dbConfig: DbConfig) : SnakeCase

internal data class Api(val server: ApiServer)

internal data class ApiServer(val autoRegistration: AutoRegistration)

/** Lets the agents register themselves with the LAPI, instead of a `cscli machines add` each. */
internal data class AutoRegistration(
    val enabled: Boolean,
    /** Shared secret the agents present to register; at least 32 characters. */
    val token: String,
    /** Networks the registering agents may come from. */
    val allowedRanges: List<String>,
)

internal data class DbConfig(
    val type: String,
    val user: String,
    val password: String,
    val dbName: String,
    val host: String,
    val port: Int,
    val sslmode: String,
    val flush: Flush,
)

/** Periodic cleanup of the database. */
internal data class Flush(
    val agentsAutodelete: AgentsAutodelete,
    val bouncersAutodelete: BouncersAutodelete,
)

/** Deletes the agents that have not logged in for the given duration. */
internal data class AgentsAutodelete(val loginPassword: String)

/** Deletes the bouncers that have not pulled decisions for the given duration. */
internal data class BouncersAutodelete(val apiKey: String)
