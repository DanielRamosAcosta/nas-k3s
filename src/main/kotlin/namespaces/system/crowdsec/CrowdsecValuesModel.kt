package namespaces.system.crowdsec

import com.fasterxml.jackson.annotation.JsonProperty

/**
 * The subset of the `crowdsec` chart's values we set; every other one keeps the chart's default.
 * Reference: https://github.com/crowdsecurity/helm-charts/blob/main/charts/crowdsec/values.yaml
 */
internal data class CrowdsecValues(
    val auth: Auth,
    val helperContainers: HelperContainers,
    val lapi: Lapi,
    val agent: Agent,
)

/** The init containers of the LAPI and the agents. */
internal data class HelperContainers(val securityContext: HelperSecurity)

/** Merged over the chart's, which already drops every capability and mounts the root read-only. */
internal data class HelperSecurity(
    val runAsNonRoot: Boolean,
    val runAsUser: Int,
    val runAsGroup: Int,
)

/** The Secret with `csLapiSecret` and `registrationToken`. */
internal data class Auth(val existingSecret: String)

/** The Local API: stores the decisions and serves them to the bouncers. */
internal data class Lapi(
    val database: LapiDatabase,
    val onlineAPI: OnlineApi,
    /** Merged over the `config.yaml.local` the chart generates. */
    val config: LapiConfig,
    val securityContext: ContainerSecurity,
    /** Extra environment variables of the crowdsec container. */
    val env: List<ChartEnvVar>,
    val podAnnotations: Map<String, String>,
    val resources: Resources,
)

internal data class LapiDatabase(
    val host: String,
    val port: Int,
    val name: String,
    val user: String,
    val sslMode: String,
    val existingSecret: String,
    val passwordKey: String,
)

/** The Secret with the Central API credentials, which are the instance's Console identity. */
internal data class OnlineApi(val existingSecret: String)

/** Reference: https://docs.crowdsec.net/docs/next/configuration/crowdsec_configuration */
internal data class LapiConfig(@get:JsonProperty("db_config") val dbConfig: DbConfig)

internal data class DbConfig(val flush: Flush)

/** Periodic cleanup of the database. */
internal data class Flush(
    @get:JsonProperty("bouncers_autodelete") val bouncersAutodelete: BouncersAutodelete
)

/** Deletes the bouncers that have not pulled decisions for the given duration. */
internal data class BouncersAutodelete(@get:JsonProperty("api_key") val apiKey: String)

/** The agents: read the logs and detect attacks, one pod per node. */
internal data class Agent(
    val hub: Hub,
    /**
     * Log sources. Reference: https://docs.crowdsec.net/docs/next/log_processor/data_sources/intro
     */
    val acquisition: List<Acquisition>,
    /** Extra files, by their path under `/etc/crowdsec`. */
    val files: Map<String, String>,
    val securityContext: ContainerSecurity,
    val podAnnotations: Map<String, String>,
    val resources: Resources,
)

/** Merged over the chart's, which already forbids escalating privileges. */
internal data class ContainerSecurity(val capabilities: Capabilities)

internal data class Capabilities(val drop: List<String>)

/** What the agents install from https://app.crowdsec.net/hub when they start. */
internal data class Hub(val collections: List<String>)

internal data class Acquisition(
    val source: String,
    val url: String,
    val query: String,
    val labels: Map<String, String>,
)

internal data class ChartEnvVar(val name: String, val valueFrom: ValueFrom)

internal data class ValueFrom(val secretKeyRef: SecretKeyRef)

internal data class SecretKeyRef(val name: String, val key: String)

internal data class Resources(val requests: Quantities, val limits: Quantities)

internal data class Quantities(val cpu: String, val memory: String)
