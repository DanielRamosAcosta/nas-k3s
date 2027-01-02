package namespaces.media.sftpgo

import namespaces.auth.authelia.OidcClient
import namespaces.auth.authelia.OidcProvider
import namespaces.databases.DatabaseLogin
import platform.PublicHost

internal fun sftpgoConfig(
    database: DatabaseLogin,
    host: PublicHost,
    sso: OidcProvider,
    client: OidcClient,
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
                        // It takes passwords whatever the login methods below say.
                        enableRestApi = false,
                        enabledLoginMethods = 3,
                        renderOpenapi = false,
                        oidc =
                            Oidc(
                                configUrl = sso.issuerUrl,
                                clientId = client.clientId,
                                redirectBaseUrl = host.url,
                                usernameField = usernameClaim.name,
                                scopes = client.grantedScopes,
                                implicitRoles = true,
                            ),
                    )
                )
            ),
        telemetry = Telemetry(bindPort = 9219, bindAddress = "0.0.0.0"),
    )
