package namespaces.monitoring.loki

import dsl.config.SnakeCase

/**
 * The subset of Loki's configuration we set; every other option keeps Loki's default. Reference:
 * https://grafana.com/docs/loki/latest/configure/
 */
internal data class LokiConfig(
    /** Off: a single tenant, so requests need no `X-Scope-OrgID` header. */
    val authEnabled: Boolean,
    val server: Server,
    val common: Common,
    val limitsConfig: LimitsConfig,
    val compactor: Compactor,
    val schemaConfig: SchemaConfig,
    val patternIngester: PatternIngester,
    val frontend: Frontend,
) : SnakeCase

internal data class Server(
    val grpcListenPort: Int,
    val logLevel: String,
    val grpcServerMaxConcurrentStreams: Int,
)

/** Settings shared by every Loki component of this single binary. */
internal data class Common(
    val instanceAddr: String,
    val pathPrefix: String,
    val storage: Storage,
    val replicationFactor: Int,
    val ring: Ring,
)

internal data class Storage(val filesystem: Filesystem)

internal data class Filesystem(val chunksDirectory: String, val rulesDirectory: String)

internal data class Ring(val kvstore: Kvstore)

/** `inmemory`: a single instance has no ring to share with anyone. */
internal data class Kvstore(val store: String)

internal data class LimitsConfig(
    /** Lets Grafana's Logs Drilldown show volume metrics without querying the raw logs. */
    val metricAggregationEnabled: Boolean,
    /** How long logs are kept; the compactor deletes older ones. */
    val retentionPeriod: String,
)

internal data class Compactor(
    /** Applies [LimitsConfig.retentionPeriod]; without it Loki never deletes anything. */
    val retentionEnabled: Boolean,
    val deleteRequestStore: String,
)

internal data class SchemaConfig(val configs: List<PeriodConfig>)

/** How the logs written from [from] on are indexed and stored. */
internal data class PeriodConfig(
    val from: String,
    val store: String,
    val objectStore: String,
    val schema: String,
    val index: Index,
)

internal data class Index(val prefix: String, val period: String)

/** Detects the recurring log patterns Logs Drilldown shows. */
internal data class PatternIngester(val enabled: Boolean, val metricAggregation: MetricAggregation)

internal data class MetricAggregation(val lokiAddress: String)

internal data class Frontend(val encoding: String)
