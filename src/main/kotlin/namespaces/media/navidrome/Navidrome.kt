package namespaces.media.navidrome

import dsl.AppScope
import dsl.networking.Reaches
import dsl.networking.Service
import dsl.pod.Memory
import dsl.pod.Mi
import dsl.pod.http
import dsl.prometheus.Scrape
import dsl.sealedsecrets.SealedSecret
import dsl.traefik.PublishedPaths
import dsl.workloads.Deployment
import dsl.workloads.DeploymentStrategy
import namespaces.auth.authelia.OidcClient
import namespaces.auth.authelia.SsoApp
import namespaces.auth.authelia.UsesSso
import namespaces.databases.sqlite.SqliteDatabase
import namespaces.databases.sqlite.UsesSqlite
import platform.AppData
import platform.Cluster
import platform.IngressRoute
import platform.Internet
import platform.MediaLibrary
import platform.Namespace
import platform.NasApp
import platform.Port
import platform.PublicHost
import platform.StandardProbes
import platform.Tmp
import platform.Variables
import versions.Images

object Navidrome : NasApp("navidrome", Namespace.MEDIA), UsesSso, UsesSqlite {
  private val host = PublicHost("music")
  private val api = service(4533)

  override val oidcClients =
      listOf(
          OidcClient(
              app = SsoApp.NAVIDROME,
              clientName = "Navidrome",
              public = true,
              consentMode = "implicit",
              pkceChallengeMethod = "S256",
              redirectUris = host.urls("/auth/plugin/oidc-login/authelia/callback"),
              scopes = listOf("openid", "profile", "email"),
          )
      )

  override val sqliteDatabase = SqliteDatabase("data", "navidrome.db")

  override fun AppScope.declare(cluster: Cluster) {
    val navidrome = Deployment {
      strategy = DeploymentStrategy.RECREATE
      Reaches(Internet.https)
      Container(Images.NAVIDROME) {
        Port(4533)
        Scrape(4533)
        Env {
          Variables(
              "ND_BASEURL" to host.url,
              "ND_ENABLETRANSCODINGCONFIG" to true,
              // 0.65 drops Last.fm from the default agents: keep it while our key can still fetch
              // metadata.
              "ND_AGENTS" to "lastfm,deezer,listenbrainz",
              // Only hides the form (`/app/#/login?password` still shows it): Subsonic apps need
              // passwords.
              "ND_HIDEPASSWORDLOGIN" to true,
              "ND_PROMETHEUS_ENABLED" to true,
          )
          SealedSecret(NavidromeSecret.entries)
        }
        Mounts {
          Mount(MediaLibrary("music/library"), at = "/library", readOnly = true)
          AppData("data") at "/data"
          Tmp()
        }
        Memory(typical = 64.Mi, max = 512.Mi)
        StandardProbes(http("/ping"))
      }
    }
    Service(api, exposing = navidrome)
    IngressRoute(api, at = host, paths = PublishedPaths.allExcept("/metrics", "/auth/login"))
  }
}
