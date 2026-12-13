package namespaces.media.jellyfin

import dsl.App
import dsl.RootScope
import dsl.networking.Service
import dsl.networking.ServiceRef
import dsl.pod.HostPathType
import dsl.pod.http
import dsl.traefik.IngressRoute
import dsl.workloads.Deployment
import namespaces.auth.authelia.OidcClient
import namespaces.auth.authelia.OidcClientCredential
import namespaces.auth.authelia.sealed
import platform.App
import platform.AppData
import platform.Gpu
import platform.MediaLibrary
import platform.Namespace
import platform.Port
import platform.ProbesWithStartup
import platform.PublicHost
import platform.Variables
import platform.publishing

private val host = PublicHost("media")

val JellyfinOidcClient =
    OidcClient(
        clientId = sealed(OidcClientCredential.JELLYFIN_CLIENT_ID),
        clientName = "Jellyfin",
        clientSecret = sealed(OidcClientCredential.JELLYFIN_CLIENT_SECRET_DIGEST),
        consentMode = "implicit",
        requirePkce = true,
        pkceChallengeMethod = "S256",
        redirectUris = host.urls("/sso/OID/redirect/Authelia"),
        scopes = listOf("openid", "profile", "groups"),
        tokenEndpointAuthMethod = "client_secret_post",
    )

context(_: RootScope)
fun Jellyfin(image: String): ServiceRef =
    App("jellyfin", Namespace.MEDIA) {
      val jellyfin = Deployment {
        Container(image) {
          Port(8096)
          Env { Variables("JELLYFIN_PublishedServerUrl" to host.url) }
          Mounts {
            AppData("config", at = "/config")
            AppData("cache", at = "/cache")
            MediaLibrary(at = "/media", readOnly = true, type = HostPathType.DIRECTORY_OR_CREATE)
          }
          Gpu()
          ProbesWithStartup(http("/health"))
        }
      }
      IngressRoute.publishing(Service.exposing(jellyfin), at = host)
    }
