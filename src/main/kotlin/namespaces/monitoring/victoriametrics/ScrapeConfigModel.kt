package namespaces.monitoring.victoriametrics

import dsl.config.SnakeCase

internal data class ScrapeConfig(val global: Global, val scrapeConfigs: List<ScrapeJob>) : SnakeCase

internal data class Global(val scrapeInterval: String)

internal data class ScrapeJob(
    val jobName: String,
    val scheme: String? = null,
    val metricsPath: String? = null,
    val params: Map<String, List<String>>? = null,
    val tlsConfig: TlsConfig? = null,
    val bearerTokenFile: String? = null,
    val kubernetesSdConfigs: List<KubernetesSdConfig>? = null,
    val staticConfigs: List<StaticConfig>? = null,
    val relabelConfigs: List<Relabel>? = null,
)

internal data class TlsConfig(val caFile: String)

internal data class KubernetesSdConfig(val role: String, val namespaces: Namespaces? = null)

internal data class Namespaces(val names: List<String>)

internal data class StaticConfig(val targets: List<String>, val labels: Map<String, String>? = null)

internal data class Relabel(
    val sourceLabels: List<String>? = null,
    val action: String? = null,
    val regex: String? = null,
    val targetLabel: String? = null,
    val replacement: String? = null,
)
