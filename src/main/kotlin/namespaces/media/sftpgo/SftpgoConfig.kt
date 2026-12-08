package namespaces.media.sftpgo

import dsl.networking.ServiceRef
import namespaces.databases.postgres.PostgresUser
import platform.OidcProvider
import platform.PublicHost

/** The port of the web UI (WebAdmin, WebClient, REST API), the app's main port. */
internal val SftpgoConfig.webPort
  get() = httpd.bindings.single().port

internal fun sftpgoConfig(
    database: ServiceRef,
    user: PostgresUser,
    host: PublicHost,
    sso: OidcProvider,
) =
    SftpgoConfig(
        dataProvider =
            DataProvider(
                driver = "postgresql",
                name = user.role,
                host = database.host,
                port = database.port,
                username = user.role,
            ),
        httpd =
            Httpd(
                listOf(
                    HttpBinding(
                        port = 8080,
                        enabledLoginMethods = 3,
                        renderOpenapi = false,
                        oidc =
                            Oidc(
                                configUrl = sso.issuerUrl,
                                redirectBaseUrl = host.url,
                                usernameField = "username",
                                scopes = listOf("openid", "profile", "email", "sftpgo"),
                                roleField = "sftpgo_role",
                                debug = true,
                            ),
                    )
                )
            ),
        telemetry = Telemetry(bindPort = 9219, bindAddress = "0.0.0.0"),
    )
