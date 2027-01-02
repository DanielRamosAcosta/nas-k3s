package namespaces.media.sftpgo

import dsl.config.SnakeCase

internal data class SftpgoConfig(
    val dataProvider: DataProvider,
    val httpd: Httpd,
    val telemetry: Telemetry,
) : SnakeCase

internal data class DataProvider(
    val driver: String,
    val name: String,
    val host: String,
    val username: String,
)

internal data class Httpd(val bindings: List<HttpBinding>)

internal data class HttpBinding(
    val enableRestApi: Boolean,
    /**
     * Bitmask: 1 OIDC on the WebAdmin UI, 2 OIDC on the WebClient UI, 4 login form on the WebAdmin
     * UI, 8 login form on the WebClient UI.
     */
    val enabledLoginMethods: Int,
    val renderOpenapi: Boolean,
    val oidc: Oidc,
)

internal data class Oidc(
    val configUrl: String,
    val clientId: String,
    val redirectBaseUrl: String,
    val usernameField: String,
    val scopes: List<String>,
    val implicitRoles: Boolean,
)

internal data class Telemetry(val bindPort: Int, val bindAddress: String)
