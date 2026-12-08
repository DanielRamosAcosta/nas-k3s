package namespaces.media.immich

import dsl.networking.ServiceRef
import platform.DOMAIN
import platform.OidcProvider
import platform.PublicHost
import platform.templateVar

private const val MAILER = "nas@mail.$DOMAIN"

internal fun immichConfig(host: PublicHost, sso: OidcProvider, machineLearning: ServiceRef) =
    ImmichConfig(
        backup = Backup(database = Toggle(enabled = false)),
        storageTemplate = Toggle(enabled = true),
        passwordLogin = Toggle(enabled = false),
        oauth =
            OAuth(
                enabled = true,
                autoRegister = true,
                buttonText = "Iniciar Sesión",
                issuerUrl = sso.discoveryUrl,
                clientId = templateVar("OAUTH_CLIENT_ID"),
                clientSecret = templateVar("OAUTH_CLIENT_SECRET"),
            ),
        machineLearning =
            MachineLearning(enabled = true, urls = listOf(machineLearning.clusterUrl())),
        notifications =
            Notifications(
                Smtp(
                    enabled = true,
                    from = "NAS <$MAILER>",
                    replyTo = MAILER,
                    transport =
                        SmtpTransport(
                            host = "smtp.eu.mailgun.org",
                            port = 587,
                            username = MAILER,
                            password = templateVar("SMTP_PASSWORD"),
                        ),
                )
            ),
        server = Server(externalDomain = host.url),
    )
