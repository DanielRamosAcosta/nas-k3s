package namespaces.media.jellyfin

import dsl.AppScope
import dsl.networking.Reaches
import dsl.networking.Service
import dsl.pod.Gi
import dsl.pod.Memory
import dsl.pod.Mi
import dsl.pod.http
import dsl.traefik.PublishedPaths
import dsl.workloads.Deployment
import dsl.workloads.DeploymentStrategy
import namespaces.auth.authelia.OidcClient
import namespaces.auth.authelia.OidcClientCredential
import namespaces.auth.authelia.SsoApp
import namespaces.auth.authelia.UsesSso
import namespaces.auth.authelia.sealed
import namespaces.databases.sqlite.SqliteDatabase
import namespaces.databases.sqlite.UsesSqlite
import platform.AppData
import platform.Cluster
import platform.Gpu
import platform.IngressRoute
import platform.Internet
import platform.MediaLibrary
import platform.Namespace
import platform.NasApp
import platform.Port
import platform.ProbesWithStartup
import platform.PublicHost
import platform.Tmp
import platform.Variables
import versions.Images

// Jellyfin cannot turn passwords off. It ignores the case and any repeated or trailing slashes.
private const val PASSWORD_LOGIN = "(?i)^/+Users/+([^/]+/+)?Authenticate(ByName)?/*$"

object Jellyfin : NasApp("jellyfin", Namespace.MEDIA), UsesSso, UsesSqlite {
  val host = PublicHost("media")
  val api = service(8096)

  override val oidcClients =
      listOf(
          OidcClient(
              app = SsoApp.JELLYFIN,
              clientName = "Jellyfin",
              clientSecret = sealed(OidcClientCredential.JELLYFIN_CLIENT_SECRET_DIGEST),
              consentMode = "implicit",
              requirePkce = true,
              pkceChallengeMethod = "S256",
              redirectUris = host.urls("/sso/OID/redirect/Authelia"),
              scopes = listOf("openid", "profile", "groups"),
              tokenEndpointAuthMethod = "client_secret_post",
          )
      )

  override val sqliteDatabase = SqliteDatabase("config/data", "jellyfin.db")

  override fun AppScope.declare(cluster: Cluster) {
    val jellyfin = Deployment {
      Reaches(Internet.https)
      strategy = DeploymentStrategy.RECREATE
      Container(Images.JELLYFIN) {
        Port(8096)
        Env { Variables("JELLYFIN_PublishedServerUrl" to host.url) }
        Mounts {
          AppData("config") at "/config"
          AppData("cache") at "/cache"
          Tmp()
          for (part in listOf("movies", "tv")) {
            Mount(MediaLibrary("$part/library"), at = "/media/$part", readOnly = true)
          }
          Mount(MediaLibrary("videos"), at = "/media/videos", readOnly = true)
        }
        Gpu()
        ProbesWithStartup(http("/health"))
        Memory(typical = 512.Mi, max = 4.Gi)
      }
    }
    Service(api, exposing = jellyfin)
    IngressRoute(api, at = host, paths = PublishedPaths.allExceptRegexp(PASSWORD_LOGIN))
  }
}
