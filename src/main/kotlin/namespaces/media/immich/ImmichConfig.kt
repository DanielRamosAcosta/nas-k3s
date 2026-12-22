package namespaces.media.immich

import namespaces.auth.authelia.OidcProvider
import namespaces.system.smtprelay.Mailer
import platform.PublicHost
import platform.templateVar

internal fun immichConfig(
    host: PublicHost,
    sso: OidcProvider,
    mail: Mailer,
    clientId: String,
) =
    ImmichConfig(
        backup = Backup(database = Toggle(enabled = false)),
        storageTemplate = Toggle(enabled = true),
        passwordLogin = Toggle(enabled = false),
        passkey = Toggle(enabled = false),
        oauth =
            OAuth(
                enabled = true,
                buttonText = "Iniciar Sesión",
                issuerUrl = sso.discoveryUrl,
                clientId = clientId,
                clientSecret = templateVar(ImmichSecret.OAUTH_CLIENT_SECRET),
            ),
        notifications =
            Notifications(
                Smtp(
                    enabled = true,
                    from = mail.sender,
                    replyTo = mail.address,
                    transport = SmtpTransport(host = mail.host, ignoreCert = true),
                )
            ),
        server = Server(externalDomain = host.url),
    )
