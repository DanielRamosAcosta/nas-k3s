package namespaces.media.sftpgo

import dsl.RootScope
import dsl.config.Naming
import dsl.config.toJson
import dsl.networking.Service
import dsl.pod.http
import dsl.sealedsecrets.SealedSecret
import dsl.traefik.IngressRoute
import dsl.workloads.Deployment
import namespaces.auth.authelia.ClaimsPolicy
import namespaces.auth.authelia.CustomClaim
import namespaces.auth.authelia.CustomScope
import namespaces.auth.authelia.OidcClient
import namespaces.auth.authelia.OidcProvider
import namespaces.auth.authelia.UserAttribute
import namespaces.auth.authelia.sealedClientId
import namespaces.auth.authelia.sealedClientSecret
import namespaces.databases.DatabasePassword
import namespaces.databases.DatabaseServer
import namespaces.databases.postgres.PostgresUser
import platform.App
import platform.ColdData
import platform.MetricsPort
import platform.Namespace
import platform.Port
import platform.PublicHost
import platform.StandardProbes
import platform.publishing

private val host = PublicHost("cloud")

internal val usernameClaim = CustomClaim("username", UserAttribute("username"))

/** `admin` makes the user an SFTPGo admin. */
internal val roleClaim =
    CustomClaim(
        "sftpgo_role",
        UserAttribute("sftpgo_role", expression = """username == "admin" ? "admin" : "user""""),
    )

val SftpgoOidcClient =
    OidcClient(
        clientId = sealedClientId("SFTPGO"),
        clientName = "SFTPGo",
        clientSecret = sealedClientSecret("SFTPGO"),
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
        tokenEndpointAuthMethod = "client_secret_post",
    )

context(_: RootScope)
fun Sftpgo(image: String, database: DatabaseServer<PostgresUser>, sso: OidcProvider) =
    App("sftpgo", Namespace.MEDIA) {
      val db = database.login(PostgresUser.SFTPGO)
      val config = sftpgoConfig(db, host, sso)

      val sftpgo = Deployment {
        // Root so SFTPGo can chown uploads to each user's host uid (the Samba shares force those
        // same users); the container keeps only the capabilities that needs.
        RunAs(user = 0, group = 0)
        FsGroup(0)
        Container(image) {
          Port(8080)
          MetricsPort(config.telemetry.bindPort)
          Env {
            SealedSecret(Secrets.oidc)
            DatabasePassword("SFTPGO_DATA_PROVIDER__PASSWORD", db)
          }
          Mounts {
            ColdData("data", at = "/srv/sftpgo")
            File(
                "sftpgo.json",
                "/etc/sftpgo",
                toJson(config, naming = Naming.SNAKE_CASE),
            )
          }
          Unprivileged("CHOWN", "DAC_OVERRIDE", "FOWNER")
          RuntimeDefaultSeccomp()
          StandardProbes(http("/healthz"))
        }
      }
      IngressRoute.publishing(Service.exposing(sftpgo), at = host)
    }
