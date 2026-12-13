package namespaces.system.crowdsec

import com.fasterxml.jackson.annotation.JsonProperty

/**
 * The subset of the `crowdsec` chart's values we set; every other one keeps the chart's default.
 * Reference: https://github.com/crowdsecurity/helm-charts/blob/main/charts/crowdsec/values.yaml
 */
internal data class CrowdsecValues(
    val secrets: ChartSecrets,
    val config: ChartConfig,
    val lapi: Lapi,
    val agent: Agent,
)

internal data class ChartSecrets(val externalSecret: ExternalSecret)

/** Overrides `lapi.secrets.csLapiSecret` and `lapi.secrets.registrationToken`. */
internal data class ExternalSecret(val name: String)

internal data class ChartConfig(
    /** Merged over the main configuration file. */
    @get:JsonProperty("config.yaml.local") val configYamlLocal: String,
    val parsers: Parsers,
    /** Custom scenarios, by file name. */
    val scenarios: Map<String, String>,
)

internal data class Parsers(
    /** Third-stage custom parsers, by file name: they enrich the events (whitelists, GeoIP…). */
    @get:JsonProperty("s02-enrich") val s02Enrich: Map<String, String>
)

/** The Local API: stores the decisions and serves them to the bouncers. */
internal data class Lapi(
    val podAnnotations: Map<String, String>,
    val persistentVolume: LapiPersistentVolumes,
    /** Central API credentials in a Secret, so they survive the pod. */
    val storeCAPICredentialsInSecret: Boolean,
    /** LAPI cscli credentials in a Secret, so they survive the pod. */
    val storeLAPICscliCredentialsInSecret: Boolean,
    /** Extra environment variables of the crowdsec container. */
    val env: List<ChartEnvVar>,
    val resources: Resources,
)

internal data class LapiPersistentVolumes(
    /** The data folder: bouncer API keys. */
    val data: Toggle,
    /** The config folder: API credentials. */
    val config: Toggle,
)

internal data class Toggle(val enabled: Boolean)

/** The agents: read the logs and detect attacks, one pod per node. */
internal data class Agent(
    val podAnnotations: Map<String, String>,
    /** Extra log sources. Reference: https://docs.crowdsec.net/docs/next/data_sources/intro */
    val additionalAcquisition: List<Acquisition>,
    /** Extra environment variables of the crowdsec container. */
    val env: List<ChartEnvVar>,
    val resources: Resources,
)

internal data class Acquisition(
    val source: String,
    val url: String,
    val query: String,
    val labels: Map<String, String>,
)

internal data class ChartEnvVar(
    val name: String,
    val value: String? = null,
    val valueFrom: ValueFrom? = null,
)

internal data class ValueFrom(val secretKeyRef: SecretKeyRef)

internal data class SecretKeyRef(val name: String, val key: String)

internal data class Resources(val requests: Quantities, val limits: Quantities)

internal data class Quantities(val cpu: String, val memory: String)
