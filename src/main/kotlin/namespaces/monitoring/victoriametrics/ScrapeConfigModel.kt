package namespaces.monitoring.victoriametrics

import dsl.config.SnakeCase

/**
 * VictoriaMetrics' `-promscrape.config`, the Prometheus scrape configuration it reads. Reference:
 * https://docs.victoriametrics.com/victoriametrics/sd_configs/
 */
internal data class ScrapeConfig(val global: Global, val scrapeConfigs: List<ScrapeJob>) : SnakeCase

internal data class Global(val scrapeInterval: String)

internal data class ScrapeJob(
    val jobName: String,
    val scheme: String? = null,
    val metricsPath: String? = null,
    val params: Map<String, List<String>>? = null,
    val tlsConfig: TlsConfig? = null,
    /** The pod's ServiceAccount token, for targets that authorize their callers. */
    val bearerTokenFile: String? = null,
    val kubernetesSdConfigs: List<KubernetesSdConfig>? = null,
    val staticConfigs: List<StaticConfig>? = null,
    val relabelConfigs: List<Relabel>? = null,
)

internal data class TlsConfig(val caFile: String)

/** Discovers the targets from the Kubernetes API, one per object of the [role]. */
internal data class KubernetesSdConfig(val role: String, val namespaces: Namespaces? = null)

internal data class Namespaces(val names: List<String>)

internal data class StaticConfig(val targets: List<String>, val labels: Map<String, String>? = null)

/** A relabeling step, applied to each discovered target before scraping it. */
internal data class Relabel(
    val sourceLabels: List<String>? = null,
    val action: String? = null,
    val regex: String? = null,
    val targetLabel: String? = null,
    val replacement: String? = null,
)
