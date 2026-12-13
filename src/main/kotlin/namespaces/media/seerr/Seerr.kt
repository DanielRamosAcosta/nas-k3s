package namespaces.media.seerr

import dsl.App
import dsl.RootScope
import dsl.networking.Service
import dsl.pod.http
import dsl.traefik.IngressRoute
import dsl.workloads.Deployment
import namespaces.auth.authelia.OidcClient
import namespaces.auth.authelia.sealedClientSecret
import namespaces.databases.DatabasePassword
import namespaces.databases.DatabaseServer
import namespaces.databases.postgres.PostgresUser
import platform.App
import platform.AppData
import platform.Namespace
import platform.Port
import platform.ProbesWithStartup
import platform.PublicHost
import platform.Timezone
import platform.Variables
import platform.publishing

private val host = PublicHost("seerr")

val SeerrOidcClient =
    OidcClient(
        clientId = "seerr",
        clientName = "Seerr",
        clientSecret = sealedClientSecret("SEERR"),
        consentMode = "implicit",
        requirePkce = true,
        pkceChallengeMethod = "S256",
        redirectUris = host.urls("/login", "/profile/settings/linked-accounts"),
        scopes = listOf("openid", "profile", "email"),
        tokenEndpointAuthMethod = "client_secret_post",
    )

context(_: RootScope)
fun Seerr(image: String, database: DatabaseServer<PostgresUser>) =
    App("seerr", Namespace.MEDIA) {
      val db = database.login(PostgresUser.SEERR)
      val seerr = Deployment {
        Container(image) {
          Port(5055)
          Env {
            Variables("DB_TYPE" to "postgres", "DB_HOST" to db.host, "DB_USER" to db.username)
            DatabasePassword("DB_PASS", db)
            Timezone()
          }
          Mounts { AppData(at = "/app/config") }
          Unprivileged()
          ProbesWithStartup(http("/api/v1/settings/public"))
        }
      }
      IngressRoute.publishing(Service.exposing(seerr), at = host)
    }
