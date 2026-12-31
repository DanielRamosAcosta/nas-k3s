package namespaces.system.argocd

import com.fasterxml.jackson.annotation.JsonProperty

/**
 * The subset of the `argo-cd` chart's values we set; every other one keeps the chart's default.
 * Reference: https://github.com/argoproj/argo-helm/blob/main/charts/argo-cd/values.yaml
 */
internal data class ArgoCdValues(
    /** Off: nothing in the cluster needs its API, UI or webhook. */
    val server: Toggle,
    /** Off: without the API server, nobody logs in. */
    val dex: Toggle,
    /** Off: Argo CD's cache lives in the cluster's Valkey. */
    val redis: Toggle,
    val notifications: Toggle,
    val externalRedis: ExternalRedis,
    val configs: Configs,
)

internal data class Toggle(val enabled: Boolean)

internal data class ExternalRedis(
    val host: String,
    /** The Secret with its `redis-username` and `redis-password`. */
    val existingSecret: String,
)

internal data class Configs(
    /** `argocd-cmd-params-cm`: the components' command-line parameters. */
    @get:JsonProperty("params") val commandParameters: CommandParameters,
    /** `argocd-cm`: Argo CD's own settings. */
    @get:JsonProperty("cm") val settings: Settings,
    val secret: SecretConfig,
)

internal data class CommandParameters(@get:JsonProperty("redis.db") val redisDb: Int)

internal data class Settings(
    /** Off, or the UI would write a password for it into `argocd-secret` when it starts. */
    @get:JsonProperty("admin.enabled") val adminEnabled: String
)

internal data class SecretConfig(
    /** The chart does not render `argocd-secret`: it comes sealed. */
    val createSecret: Boolean
)
