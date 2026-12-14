package namespaces.media.sftpgo

import dsl.AppScope
import dsl.config.ConfigMap
import dsl.config.toJson
import dsl.networking.Service
import dsl.pod.http
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.Deployment
import namespaces.auth.authelia.Authelia
import namespaces.auth.authelia.ClaimsPolicy
import namespaces.auth.authelia.CustomClaim
import namespaces.auth.authelia.CustomScope
import namespaces.auth.authelia.OidcClient
import namespaces.auth.authelia.OidcClientCredential
import namespaces.auth.authelia.UserAttribute
import namespaces.auth.authelia.UsesSso
import namespaces.auth.authelia.sealed
import namespaces.databases.postgres.Postgres
import namespaces.databases.postgres.PostgresUser
import platform.Cluster
import platform.ColdData
import platform.IngressRoute
import platform.MetricsPort
import platform.Namespace
import platform.NasApp
import platform.Port
import platform.PublicHost
import platform.StandardProbes
import versions.Images

internal val usernameClaim = CustomClaim("username", UserAttribute("username"))

/** `admin` makes the user an SFTPGo admin. */
internal val roleClaim =
    CustomClaim(
        "sftpgo_role",
        UserAttribute("sftpgo_role", expression = """username == "admin" ? "admin" : "user""""),
    )

object Sftpgo : NasApp("sftpgo", Namespace.MEDIA), UsesSso {
  private val host = PublicHost("cloud")
  private val api = service(8080)

  private val oidcClient =
      OidcClient(
          clientId = "sftpgo",
          clientName = "SFTPGo",
          clientSecret = sealed(OidcClientCredential.SFTPGO_CLIENT_SECRET_DIGEST),
          claimsPolicy =
              ClaimsPolicy(
                  "sftpgo",
                  idToken = listOf(usernameClaim.name, roleClaim.name),
                  customClaims = listOf(usernameClaim, roleClaim),
              ),
          consentMode = "implicit",
          redirectUris = host.urls("/web/oidc/redirect"),
          scopes = listOf("openid", "profile", "email"),
          customScopes = listOf(CustomScope("sftpgo", claims = listOf(usernameClaim, roleClaim))),
      )

  override val oidcClients = listOf(oidcClient)

  override fun AppScope.declare(cluster: Cluster) {
    val db = Postgres.login(PostgresUser.SFTPGO)
    val dbPassword = SealedSecret(db.password())
    val settings = sftpgoConfig(db, host, Authelia.provider, oidcClient)
    val config = ConfigMap("sftpgo.json", settings.toJson())

    val sftpgo = Deployment {
      // Root so SFTPGo can chown uploads to each user's host uid (the Samba shares force those
      // same users); the container keeps only the capabilities that needs.
      RunAs(user = 0, group = 0)
      FsGroup(0)
      Container(Images.SFTPGO) {
        Port(8080)
        MetricsPort(settings.telemetry.bindPort)
        Env {
          SealedSecret(SftpgoOidcSecret.entries)
          "SFTPGO_DATA_PROVIDER__PASSWORD" from dbPassword
        }
        Mounts {
          ColdData("data") at "/srv/sftpgo"
          config at "/etc/sftpgo"
        }
        Unprivileged("CHOWN", "DAC_OVERRIDE", "FOWNER")
        RuntimeDefaultSeccomp()
        StandardProbes(http("/healthz"))
      }
    }
    Service(api, exposing = sftpgo)
    IngressRoute(api, at = host)
  }
}
