package namespaces.media.sftpgo

import dsl.config.SnakeCase

/**
 * The subset of SFTPGo's configuration file (`sftpgo.json`) we set; every other option keeps
 * SFTPGo's default. Reference: https://github.com/drakkan/sftpgo/blob/main/sftpgo.json
 */
internal data class SftpgoConfig(
    val dataProvider: DataProvider,
    val httpd: Httpd,
    val telemetry: Telemetry,
) : SnakeCase

/** The password is read from the `SFTPGO_DATA_PROVIDER__PASSWORD` variable, not from the file. */
internal data class DataProvider(
    val driver: String,
    val name: String,
    val host: String,
    val username: String,
)

internal data class Httpd(val bindings: List<HttpBinding>)

/** Listens on SFTPGo's default port, 8080. */
internal data class HttpBinding(
    /**
     * Bitmask: 1 OIDC on the WebAdmin UI, 2 OIDC on the WebClient UI, 4 login form on the WebAdmin
     * UI, 8 login form on the WebClient UI. Current SFTPGo documents the inverse option,
     * `disabled_login_methods`, with the same bits.
     */
    val enabledLoginMethods: Int,
    val renderOpenapi: Boolean,
    val oidc: Oidc,
)

/** The client secret is read from the `SFTPGO_HTTPD__BINDINGS__0__OIDC__CLIENT_SECRET` variable. */
internal data class Oidc(
    /** Provider discovery URL; SFTPGo refuses to start if it cannot reach it. */
    val configUrl: String,
    val clientId: String,
    /** Base URL for the callback: SFTPGo appends `/web/oidc/redirect` to it. */
    val redirectBaseUrl: String,
    /** ID token claim mapped to the SFTPGo username. */
    val usernameField: String,
    /** `openid` is required. */
    val scopes: List<String>,
    /**
     * Takes the role from the login link used (WebAdmin or WebClient) instead of a token claim, so
     * one identity reaches both UIs; the WebAdmin still requires an SFTPGo admin with that
     * username.
     */
    val implicitRoles: Boolean,
)

internal data class Telemetry(val bindPort: Int, val bindAddress: String)
