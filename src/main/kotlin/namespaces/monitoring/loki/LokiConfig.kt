package namespaces.monitoring.loki

internal fun lokiConfig(dataDir: String, port: Int) =
    LokiConfig(
        authEnabled = false,
        server =
            Server(grpcListenPort = 9096, logLevel = "warn", grpcServerMaxConcurrentStreams = 1000),
        common =
            Common(
                instanceAddr = "127.0.0.1",
                pathPrefix = dataDir,
                storage =
                    Storage(
                        Filesystem(
                            chunksDirectory = "$dataDir/chunks",
                            rulesDirectory = "$dataDir/rules",
                        )
                    ),
                replicationFactor = 1,
                ring = Ring(Kvstore(store = "inmemory")),
            ),
        limitsConfig = LimitsConfig(metricAggregationEnabled = true, retentionPeriod = "720h"),
        compactor = Compactor(retentionEnabled = true, deleteRequestStore = "filesystem"),
        schemaConfig =
            SchemaConfig(
                listOf(
                    PeriodConfig(
                        from = "2020-08-22",
                        store = "tsdb",
                        objectStore = "filesystem",
                        schema = "v13",
                        index = Index(prefix = "index_", period = "24h"),
                    )
                )
            ),
        patternIngester =
            PatternIngester(
                enabled = true,
                metricAggregation = MetricAggregation(lokiAddress = "localhost:$port"),
            ),
        frontend = Frontend(encoding = "protobuf"),
        analytics = Analytics(reportingEnabled = false),
    )
