package namespaces.media.seerr

import dsl.App
import dsl.RootScope
import dsl.networking.Service
import dsl.pod.http
import dsl.traefik.IngressRoute
import dsl.workloads.Deployment
import namespaces.auth.authelia.OidcClient
import namespaces.auth.authelia.OidcClientCredential
import namespaces.auth.authelia.sealed
import namespaces.databases.DatabasePassword
import namespaces.databases.DatabaseServer
import namespaces.databases.postgres.PostgresUser
import namespaces.system.crowdsec.Whitelist
import namespaces.system.crowdsec.WhitelistRule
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
        clientSecret = sealed(OidcClientCredential.SEERR_CLIENT_SECRET_DIGEST),
        consentMode = "implicit",
        requirePkce = true,
        pkceChallengeMethod = "S256",
        redirectUris = host.urls("/login", "/profile/settings/linked-accounts"),
        scopes = listOf("openid", "profile", "email"),
        tokenEndpointAuthMethod = "client_secret_post",
    )

val SeerrApiWhitelist =
    Whitelist(
        name = "nas-k3s/seerr-api-whitelist",
        description =
            "Seerr's UI fires dozens of parallel API calls per page, which trips http-crawl-non_statics",
        filter = "evt.Meta.service == 'http' && evt.Meta.log_type == 'http_access-log'",
        whitelist =
            WhitelistRule(
                reason = "authenticated Seerr API traffic",
                // Seerr answers 401 on these routes without a session, so only logged-in traffic
                // is skipped.
                expression =
                    listOf(
                        "evt.Meta.target_fqdn == '${host.name}' && " +
                            "evt.Meta.http_path startsWith '/api/v1/' && evt.Meta.http_status == '200'"
                    ),
            ),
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
