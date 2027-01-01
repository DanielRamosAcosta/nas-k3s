package namespaces.monitoring.loki

import dsl.config.SnakeCase

internal data class LokiConfig(
    val authEnabled: Boolean,
    val server: Server,
    val common: Common,
    val limitsConfig: LimitsConfig,
    val compactor: Compactor,
    val schemaConfig: SchemaConfig,
    val patternIngester: PatternIngester,
    val frontend: Frontend,
    val analytics: Analytics,
) : SnakeCase

internal data class Server(
    val grpcListenPort: Int,
    val logLevel: String,
    val grpcServerMaxConcurrentStreams: Int,
)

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

internal data class Kvstore(val store: String)

internal data class LimitsConfig(
    val metricAggregationEnabled: Boolean,
    val retentionPeriod: String,
)

internal data class Compactor(
    val retentionEnabled: Boolean,
    val deleteRequestStore: String,
)

internal data class SchemaConfig(val configs: List<PeriodConfig>)

internal data class PeriodConfig(
    val from: String,
    val store: String,
    val objectStore: String,
    val schema: String,
    val index: Index,
)

internal data class Index(val prefix: String, val period: String)

internal data class PatternIngester(val enabled: Boolean, val metricAggregation: MetricAggregation)

internal data class MetricAggregation(val lokiAddress: String)

internal data class Frontend(val encoding: String)

internal data class Analytics(val reportingEnabled: Boolean)
