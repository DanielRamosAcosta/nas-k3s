package namespaces.media.seerr

import dsl.AppScope
import dsl.config.ConfigMap
import dsl.config.toJson
import dsl.networking.Service
import dsl.pod.http
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.Deployment
import namespaces.arr.radarr.Radarr
import namespaces.arr.sonarr.Sonarr
import namespaces.auth.authelia.Authelia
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
import namespaces.system.smtprelay.SmtpRelay
import platform.AppData
import platform.Cluster
import platform.IngressRoute
import platform.Namespace
import platform.NasApp
import platform.Port
import platform.ProbesWithStartup
import platform.PublicHost
import platform.RenderTemplates
import platform.Timezone
import platform.Variables
import platform.at
import versions.Images

/**
 * Requests for movies and series. Its settings are edited in its UI and live in `settings.json`,
 * which it rewrites itself: the ones declared here only seed that file when it is missing, to
 * recover the app from the repo and its database.
 */
object Seerr : NasApp("seerr", Namespace.MEDIA), UsesSso, WatchedByCrowdsec {
  private val host = PublicHost("seerr")
  private val api = service(5055)

  private val oidcClient =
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

  override val oidcClients = listOf(oidcClient)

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
    val secrets = SealedSecret(SeerrSecret.entries)
    val servarrKeys =
        listOf(Radarr, Sonarr).associate { apiKeyVariable(it) to SealedSecret(it.apiKey) }
    val settings =
        ConfigMap(
            "settings.json",
            seerrSettings(Authelia.provider, oidcClient, SmtpRelay.mailer).toJson(),
        )

    val seerr = Deployment {
      // The image's user, so that the seeded file belongs to it.
      RunAs(user = 1000, group = 1000)
      val rendered =
          RenderTemplates(settings) {
            Secret(secrets)
            servarrKeys.forEach { (variable, key) -> variable from key }
          }
      InitContainer("seed-settings", Images.BUSYBOX) {
        Command("sh", "-c", "[ -e /config/settings.json ] || cp /seed/settings.json /config/")
        Mounts {
          AppData() at "/config"
          rendered[settings] at "/seed/settings.json"
        }
      }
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
