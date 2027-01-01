package namespaces.system.crowdsec

import com.fasterxml.jackson.annotation.JsonProperty

internal data class CrowdsecValues(
    val auth: Auth,
    val helperContainers: HelperContainers,
    val lapi: Lapi,
    val agent: Agent,
)

internal data class HelperContainers(val securityContext: HelperSecurity)

internal data class HelperSecurity(
    val runAsNonRoot: Boolean,
    val runAsUser: Int,
    val runAsGroup: Int,
)

internal data class Auth(val existingSecret: String)

internal data class Lapi(
    val database: LapiDatabase,
    val onlineAPI: OnlineApi,
    val config: LapiConfig,
    val podSpec: PodSettings,
    val securityContext: ContainerSecurity,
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

internal data class OnlineApi(val existingSecret: String)

internal data class LapiConfig(@get:JsonProperty("db_config") val dbConfig: DbConfig)

internal data class DbConfig(val flush: Flush)

internal data class Flush(
    @get:JsonProperty("bouncers_autodelete") val bouncersAutodelete: BouncersAutodelete
)

internal data class BouncersAutodelete(@get:JsonProperty("api_key") val apiKey: String)

internal data class Agent(
    val hub: Hub,
    val acquisition: List<Acquisition>,
    val files: Map<String, String>,
    val podSpec: PodSettings,
    val securityContext: ContainerSecurity,
    val podAnnotations: Map<String, String>,
    val resources: Resources,
)

internal data class PodSettings(val hostUsers: Boolean)

internal data class ContainerSecurity(val capabilities: Capabilities)

internal data class Capabilities(val drop: List<String>)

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
