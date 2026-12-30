package namespaces.media.seerr

import namespaces.arr.MediaServarr
import namespaces.arr.radarr.Radarr
import namespaces.arr.sonarr.Sonarr
import namespaces.auth.authelia.OidcClient
import namespaces.auth.authelia.OidcProvider
import namespaces.media.jellyfin.Jellyfin
import namespaces.system.smtprelay.Mailer
import platform.templateVar

internal fun seerrSettings(sso: OidcProvider, client: OidcClient, mail: Mailer) =
    SeerrSettings(
        main =
            Main(
                localLogin = false,
                mediaServerLogin = false,
                oidcLogin = true,
                discoverRegion = "",
                streamingRegion = "ES",
                mediaServerType = 2,
                locale = "es",
            ),
        jellyfin = jellyfin,
        oidc = Oidc(listOf(login(sso, client))),
        radarr =
            listOf(
                server(Radarr, "Radarr", activeProfileId = 8).copy(minimumAvailability = "released")
            ),
        sonarr =
            listOf(
                server(Sonarr, "Sonarr", activeProfileId = 7)
                    .copy(
                        activeLanguageProfileId = 1,
                        animeSeriesType = "anime",
                        activeAnimeDirectory = "",
                        animeTags = emptyList(),
                        enableSeasonFolders = true,
                        monitorNewItems = "all",
                    )
            ),
        public = Public(initialized = true),
        notifications = Notifications(Agents(email(mail))),
    )

private val jellyfin =
    JellyfinServer(
        name = "nas",
        ip = Jellyfin.api.host,
        port = Jellyfin.api.port,
        externalHostname = Jellyfin.host.url,
        libraries =
            listOf(
                Library(
                    id = "ed2a25286c558a96e1424971742ca250",
                    name = "Películas",
                    enabled = true,
                    type = "movie",
                ),
                Library(
                    id = "5ddaa59a73205234890fdcfc683e14ed",
                    name = "Series",
                    enabled = true,
                    type = "show",
                ),
                Library(
                    id = "fd842ba74709ccaec75bb8fcb3ff3f04",
                    name = "Videoclips",
                    enabled = false,
                    type = "show",
                ),
            ),
        serverId = "d89b4c241a0748c38141b3ac50fed751",
        apiKey = templateVar(SeerrSecret.JELLYFIN_API_KEY),
    )

private fun login(sso: OidcProvider, client: OidcClient) =
    OidcLogin(
        slug = "authelia",
        name = "Authelia",
        issuerUrl = sso.issuerUrl,
        clientId = client.clientId,
        clientSecret = templateVar(SeerrSecret.OIDC_CLIENT_SECRET),
        logo = "https://www.authelia.com/images/branding/logo-cropped.png",
        scopes = client.scopes.joinToString(" "),
        newUserLogin = true,
    )

private fun email(mail: Mailer) =
    Email(
        enabled = true,
        options =
            EmailOptions(
                emailFrom = mail.address,
                senderName = mail.name,
                smtpHost = mail.host,
                smtpPort = mail.port,
                allowSelfSigned = true,
            ),
    )

/** The variable the template takes the API key of [app] from. */
internal fun apiKeyVariable(app: MediaServarr) = "${app.name.uppercase()}_API_KEY"

/** [activeProfileId] is the id the app gave to the 1080p profile Recyclarr keeps. */
private fun server(app: MediaServarr, name: String, activeProfileId: Int) =
    ServarrServer(
        id = 0,
        name = name,
        hostname = app.api.host,
        port = app.api.port,
        apiKey = templateVar(apiKeyVariable(app)),
        activeProfileId = activeProfileId,
        activeProfileName = "1080p",
        activeDirectory = "/data/${app.library}/library",
        externalUrl = "http://localhost:${app.api.port}",
    )
