package namespaces.media.sftpgo

import namespaces.databases.DatabaseLogin
import platform.OidcProvider
import platform.PublicHost

internal fun sftpgoConfig(
    database: DatabaseLogin,
    host: PublicHost,
    sso: OidcProvider,
) =
    SftpgoConfig(
        dataProvider =
            DataProvider(
                driver = "postgresql",
                name = database.name,
                host = database.host,
                username = database.username,
            ),
        httpd =
            Httpd(
                listOf(
                    HttpBinding(
                        enabledLoginMethods = 3,
                        renderOpenapi = false,
                        oidc =
                            Oidc(
                                configUrl = sso.issuerUrl,
                                redirectBaseUrl = host.url,
                                usernameField = "username",
                                scopes = listOf("openid", "profile", "email", "sftpgo"),
                                roleField = "sftpgo_role",
                            ),
                    )
                )
            ),
        telemetry = Telemetry(bindPort = 9219, bindAddress = "0.0.0.0"),
    )
