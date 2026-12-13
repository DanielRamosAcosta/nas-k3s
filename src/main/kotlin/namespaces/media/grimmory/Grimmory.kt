package namespaces.media.grimmory

import dsl.App
import dsl.RootScope
import dsl.networking.Service
import dsl.pod.http
import dsl.traefik.IngressRoute
import dsl.workloads.Deployment
import kotlin.time.Duration.Companion.minutes
import namespaces.auth.authelia.ClaimsPolicy
import namespaces.auth.authelia.OidcClient
import namespaces.auth.authelia.OidcClientCredential
import namespaces.auth.authelia.sealed
import namespaces.databases.DatabasePassword
import namespaces.databases.DatabaseServer
import namespaces.databases.mariadb.MariaDbUser
import platform.App
import platform.ColdData
import platform.Namespace
import platform.Port
import platform.ProbesWithStartup
import platform.PublicHost
import platform.Timezone
import platform.Variables
import platform.publishing

private val host = PublicHost("books")

val GrimmoryOidcClient =
    OidcClient(
        clientId = sealed(OidcClientCredential.GRIMMORY_CLIENT_ID),
        clientName = "Grimmory",
        public = true,
        claimsPolicy =
            ClaimsPolicy(
                "grimmory",
                idToken = listOf("email", "email_verified", "preferred_username", "name", "groups"),
            ),
        consentMode = "implicit",
        pkceChallengeMethod = "S256",
        redirectUris = host.urls("/oauth2-callback"),
        scopes = listOf("openid", "offline_access", "profile", "email", "groups"),
        grantTypes = listOf("authorization_code", "refresh_token"),
    )

context(_: RootScope)
fun Grimmory(image: String, database: DatabaseServer<MariaDbUser>) =
    App("grimmory", Namespace.MEDIA) {
      val db = database.login(MariaDbUser.GRIMMORY)
      val grimmory = Deployment {
        Container(image) {
          Port(6060)
          Env {
            Variables(
                "DATABASE_HOST" to db.host,
                "DATABASE_NAME" to db.name,
                "DATABASE_USERNAME" to db.username,
                "LOGGING_CONFIG" to "/config/logback-spring.xml",
            )
            DatabasePassword("DATABASE_PASSWORD", db)
            Timezone()
          }
          Mounts {
            ColdData("data", at = "/app/data")
            ColdData("books", at = "/books")
            ColdData("bookdrop", at = "/bookdrop")
            File("logback-spring.xml", "/config")
          }
          ProbesWithStartup(http("/api/v1/healthcheck"), startupTimeout = 10.minutes)
        }
      }
      IngressRoute.publishing(Service.exposing(grimmory), at = host)
    }
