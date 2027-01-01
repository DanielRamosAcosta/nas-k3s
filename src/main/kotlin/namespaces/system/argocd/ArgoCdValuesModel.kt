package namespaces.system.argocd

import com.fasterxml.jackson.annotation.JsonProperty

internal data class ArgoCdValues(
    val global: Global,
    val server: Toggle,
    val dex: Toggle,
    val redis: Toggle,
    val notifications: Toggle,
    val externalRedis: ExternalRedis,
    val configs: Configs,
)

internal data class Global(val networkPolicy: NetworkPolicyValues)

internal data class NetworkPolicyValues(val create: Boolean)

internal data class Toggle(val enabled: Boolean)

internal data class ExternalRedis(
    val host: String,
    val existingSecret: String,
)

internal data class Configs(
    @get:JsonProperty("params") val commandParameters: CommandParameters,
    @get:JsonProperty("cm") val settings: Settings,
    val secret: SecretConfig,
)

internal data class CommandParameters(@get:JsonProperty("redis.db") val redisDb: Int)

internal data class Settings(
    /** Off, or the UI would write a password for it into `argocd-secret` when it starts. */
    @get:JsonProperty("admin.enabled") val adminEnabled: String
)

internal data class SecretConfig(val createSecret: Boolean)
