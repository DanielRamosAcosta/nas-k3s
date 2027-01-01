package namespaces.monitoring.grafana

internal data class Datasources(
    val apiVersion: Int,
    val prune: Boolean,
    val datasources: List<Datasource>,
)

internal data class Datasource(
    val name: String,
    val type: String,
    val url: String,
    val isDefault: Boolean? = null,
    val jsonData: JsonData,
)

internal data class JsonData(val timeout: Int)
