package namespaces.databases.couchdb

import com.fasterxml.jackson.annotation.JsonProperty
import dsl.config.SnakeCase

/**
 * The subset of CouchDB's configuration we set, as an `.ini` in `local.d/`; every other option
 * keeps CouchDB's default. Reference: https://docs.couchdb.org/en/stable/config/index.html
 */
internal data class CouchDbConfig(
    val couchdb: CouchDbSettings,
    val chttpd: Chttpd,
    val httpd: Httpd,
    val cors: Cors,
) : SnakeCase

internal data class CouchDbSettings(
    /** A single node that never joins a cluster, so CouchDB creates its system databases alone. */
    val singleNode: Boolean,
    /** Largest document accepted, in bytes. */
    val maxDocumentSize: Int,
)

internal data class Chttpd(
    /** Rejects every request without credentials, `/_up` included. */
    val requireValidUser: Boolean,
    val enableCors: Boolean,
)

internal data class Httpd(
    /** Makes clients without credentials ask for them, instead of failing. */
    @get:JsonProperty("WWW-Authenticate") val wwwAuthenticate: String
)

internal data class Cors(
    /** Accepts the cookies and the Authorization header of cross-origin requests. */
    val credentials: Boolean,
    val origins: List<String>,
    val headers: List<String>,
    val methods: List<String>,
    /** Seconds the browsers cache a preflight answer. */
    val maxAge: Int,
)
