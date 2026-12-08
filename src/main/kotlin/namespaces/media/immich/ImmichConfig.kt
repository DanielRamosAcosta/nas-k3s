package namespaces.media.immich

import dsl.networking.ServiceRef
import namespaces.system.smtprelay.Mailer
import platform.OidcProvider
import platform.PublicHost
import platform.templateVar

internal fun immichConfig(
    host: PublicHost,
    sso: OidcProvider,
    mail: Mailer,
    machineLearning: ServiceRef,
) =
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
                    from = mail.sender,
                    replyTo = mail.address,
                    transport =
                        SmtpTransport(host = mail.host, port = mail.port, ignoreCert = true),
                )
            ),
        server = Server(externalDomain = host.url),
    )
