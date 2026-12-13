package namespaces.system.argocd

import com.fasterxml.jackson.annotation.JsonProperty

/**
 * The subset of the `argo-cd` chart's values we set; every other one keeps the chart's default.
 * Reference: https://github.com/argoproj/argo-helm/blob/main/charts/argo-cd/values.yaml
 */
internal data class ArgoCdValues(
    val global: Global,
    /** Off: users log in through Authelia, not through Dex. */
    val dex: Toggle,
    /** Off: Argo CD's cache lives in the cluster's Valkey. */
    val redis: Toggle,
    val notifications: Toggle,
    val externalRedis: ExternalRedis,
    val configs: Configs,
)

internal data class Global(
    /** The public domain, for the links Argo CD builds. */
    val domain: String
)

internal data class Toggle(val enabled: Boolean)

internal data class ExternalRedis(val host: String)

internal data class Configs(
    /** `argocd-cmd-params-cm`: the components' command-line parameters. */
    @get:JsonProperty("params") val commandParameters: CommandParameters,
    /** `argocd-cm`: Argo CD's own settings. */
    @get:JsonProperty("cm") val settings: Settings,
    /** `argocd-rbac-cm`. */
    val rbac: Rbac,
    val secret: SecretConfig,
)

internal data class CommandParameters(
    /** Plain HTTP: Traefik terminates TLS. */
    @get:JsonProperty("server.insecure") val serverInsecure: Boolean,
    @get:JsonProperty("redis.db") val redisDb: Int,
)

internal data class Settings(
    @get:JsonProperty("admin.enabled") val adminEnabled: String,
    @get:JsonProperty("oidc.config") val oidcConfig: String,
)

internal data class Rbac(@get:JsonProperty("policy.csv") val policyCsv: String)

internal data class SecretConfig(
    /** The chart does not render `argocd-secret`: it comes sealed. */
    val createSecret: Boolean
)

/** `oidc.config`; `$<secret>:<key>` reads a value from a Secret labelled part of Argo CD. */
internal data class OidcConfig(
    val name: String,
    val issuer: String,
    val clientID: String,
    val clientSecret: String,
    val cliClientID: String,
    val requestedScopes: List<String>,
)
