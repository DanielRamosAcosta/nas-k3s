package namespaces.media.sftpgo

/**
 * The subset of SFTPGo's configuration file (`sftpgo.json`) we set; every other option keeps
 * SFTPGo's default. Reference: https://github.com/drakkan/sftpgo/blob/main/sftpgo.json
 */
internal data class SftpgoConfig(
    val dataProvider: DataProvider,
    val httpd: Httpd,
    val telemetry: Telemetry,
)

/** The password is read from the `SFTPGO_DATA_PROVIDER__PASSWORD` variable, not from the file. */
internal data class DataProvider(
    val driver: String,
    val name: String,
    val host: String,
    val port: Int,
    val username: String,
)

internal data class Httpd(val bindings: List<HttpBinding>)

internal data class HttpBinding(
    val port: Int,
    /**
     * Bitmask: 1 OIDC on the WebAdmin UI, 2 OIDC on the WebClient UI, 4 login form on the WebAdmin
     * UI, 8 login form on the WebClient UI. Current SFTPGo documents the inverse option,
     * `disabled_login_methods`, with the same bits.
     */
    val enabledLoginMethods: Int,
    val renderOpenapi: Boolean,
    val oidc: Oidc,
)

/** Client id and secret are read from the `SFTPGO_HTTPD__BINDINGS__0__OIDC__*` variables. */
internal data class Oidc(
    /** Provider discovery URL; SFTPGo refuses to start if it cannot reach it. */
    val configUrl: String,
    /** Base URL for the callback: SFTPGo appends `/web/oidc/redirect` to it. */
    val redirectBaseUrl: String,
    /** ID token claim mapped to the SFTPGo username. */
    val usernameField: String,
    /** `openid` is required. */
    val scopes: List<String>,
    /** ID token claim mapped to an SFTPGo role; the value `admin` makes the user an admin. */
    val roleField: String,
    /** Logs the received id_token at debug level. */
    val debug: Boolean,
)

internal data class Telemetry(val bindPort: Int, val bindAddress: String)
