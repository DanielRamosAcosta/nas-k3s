package namespaces.databases.postgres

/**
 * Custom queries of postgres-exporter (`--extend.query-path`, deprecated but still honoured): each
 * yields `<name>_<column>` metrics, and its LABEL columns become their labels. Reference:
 * https://github.com/prometheus-community/postgres_exporter#adding-new-metrics-via-a-config-file
 */
internal data class CustomQuery(val query: String, val metrics: List<Map<String, Column>>)

internal data class Column(
    /** `LABEL`, `GAUGE` or `COUNTER`. */
    val usage: String,
    val description: String,
)

// Not the size of each database: the built-in collector already emits pg_database_size_bytes,
// and a custom query with the same name makes the whole /metrics fail with HTTP 500.
internal val exporterQueries =
    mapOf(
        // How fresh each database's last logical dump is, from the marker table the dump job
        // writes: pg_backup_last_backup_epoch{db="..."}. It has no built-in equivalent.
        "pg_backup" to
            CustomQuery(
                query =
                    "SELECT db, extract(epoch FROM finished_at) AS last_backup_epoch FROM backup_log",
                metrics =
                    listOf(
                        mapOf("db" to Column("LABEL", "Nombre de la base de datos respaldada")),
                        mapOf(
                            "last_backup_epoch" to
                                Column(
                                    "GAUGE",
                                    "Epoch (segundos UTC) del último dump lógico completado",
                                )
                        ),
                    ),
            )
    )
