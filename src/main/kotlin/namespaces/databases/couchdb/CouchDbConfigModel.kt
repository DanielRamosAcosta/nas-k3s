package namespaces.databases.couchdb

import com.fasterxml.jackson.annotation.JsonProperty
import dsl.config.SnakeCase

internal data class CouchDbConfig(
    val couchdb: CouchDbSettings,
    val chttpd: Chttpd,
    val httpd: Httpd,
    val cors: Cors,
) : SnakeCase

internal data class CouchDbSettings(
    val singleNode: Boolean,
    val maxDocumentSize: Int,
)

internal data class Chttpd(
    val requireValidUser: Boolean,
    val enableCors: Boolean,
)

internal data class Httpd(@get:JsonProperty("WWW-Authenticate") val wwwAuthenticate: String)

internal data class Cors(
    val credentials: Boolean,
    val origins: List<String>,
    val headers: List<String>,
    val methods: List<String>,
    val maxAge: Int,
)
