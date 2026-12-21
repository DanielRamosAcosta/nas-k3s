package namespaces.media.seerr

import dsl.AppScope
import dsl.networking.Service
import dsl.pod.http
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.Deployment
import namespaces.auth.authelia.OidcClient
import namespaces.auth.authelia.OidcClientCredential
import namespaces.auth.authelia.UsesSso
import namespaces.auth.authelia.sealed
import namespaces.databases.postgres.Postgres
import namespaces.databases.postgres.PostgresUser
import namespaces.system.crowdsec.HttpStatus
import namespaces.system.crowdsec.Meta
import namespaces.system.crowdsec.WatchedByCrowdsec
import namespaces.system.crowdsec.Whitelist
import namespaces.system.crowdsec.WhitelistRule
import namespaces.system.crowdsec.allOf
import platform.AppData
import platform.Cluster
import platform.IngressRoute
import platform.Namespace
import platform.NasApp
import platform.Port
import platform.ProbesWithStartup
import platform.PublicHost
import platform.Timezone
import platform.Variables
import versions.Images

object Seerr : NasApp("seerr", Namespace.MEDIA), UsesSso, WatchedByCrowdsec {
  private val host = PublicHost("seerr")
  private val api = service(5055)

  override val oidcClients =
      listOf(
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
      )

  override val whitelists =
      listOf(
          Whitelist(
              name = "nas-k3s/seerr-api-whitelist",
              description =
                  "Seerr's UI fires dozens of parallel API calls per page, which trips http-crawl-non_statics",
              filter = allOf(Meta.service eq "http", Meta.logType eq "http_access-log"),
              whitelist =
                  WhitelistRule(
                      reason = "authenticated Seerr API traffic",
                      // Seerr answers 401 on these routes without a session, so only logged-in
                      // traffic is skipped.
                      expression =
                          listOf(
                              allOf(
                                  Meta.targetFqdn eq host.name,
                                  Meta.httpPath startsWith "/api/v1/",
                                  Meta.httpStatus eq HttpStatus.OK,
                              )
                          ),
                  ),
          )
      )

  override fun AppScope.declare(cluster: Cluster) {
    val db = Postgres.login(PostgresUser.SEERR)
    val dbPassword = SealedSecret(db.password())
    val seerr = Deployment {
      Container(Images.SEERR) {
        Port(5055)
        Env {
          Variables("DB_TYPE" to "postgres", "DB_HOST" to db.host, "DB_USER" to db.username)
          "DB_PASS" from dbPassword
          Timezone()
        }
        Mounts { AppData() at "/app/config" }
        Unprivileged()
        ProbesWithStartup(http("/api/v1/settings/public"))
      }
    }
    Service(api, exposing = seerr)
    IngressRoute(api, at = host)
  }
}
