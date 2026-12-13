package namespaces.monitoring.grafana

/**
 * A provisioning file of Grafana's data sources. Reference:
 * https://grafana.com/docs/grafana/latest/administration/provisioning/#data-sources
 */
internal data class Datasources(
    val apiVersion: Int,
    /** Deletes the data sources provisioned before but no longer in a file. */
    val prune: Boolean,
    val datasources: List<Datasource>,
)

internal data class Datasource(
    val name: String,
    val type: String,
    val url: String,
    /** The one Explore and new panels start with. */
    val isDefault: Boolean? = null,
    val jsonData: JsonData,
)

internal data class JsonData(
    /** Seconds before a query is cancelled. */
    val timeout: Int
)
