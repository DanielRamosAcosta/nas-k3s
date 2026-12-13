package namespaces.media.immich

import dsl.App
import dsl.RootScope
import dsl.config.toJson
import dsl.networking.Service
import dsl.pod.http
import dsl.sealedsecrets.SealedSecret
import dsl.traefik.IngressRoute
import dsl.traefik.RateLimit
import dsl.workloads.Deployment
import dsl.workloads.DeploymentStrategy
import kotlin.time.Duration.Companion.seconds
import namespaces.auth.authelia.OidcClient
import namespaces.auth.authelia.OidcClientCredential
import namespaces.auth.authelia.OidcProvider
import namespaces.auth.authelia.sealed
import namespaces.databases.DatabasePassword
import namespaces.databases.DatabaseServer
import namespaces.databases.postgres.PostgresUser
import namespaces.databases.valkey.ValkeyDatabase
import namespaces.databases.valkey.ValkeyServer
import namespaces.system.crowdsec.Bouncer
import namespaces.system.crowdsec.CrowdsecLapi
import namespaces.system.smtprelay.Mailer
import platform.App
import platform.AppData
import platform.ColdData
import platform.Exporter
import platform.GeoBlock
import platform.MetricsPort
import platform.Namespace
import platform.Port
import platform.ProbesWithStartup
import platform.PublicHost
import platform.Template
import platform.Variables
import platform.publishing

private const val CONFIG_FILE = "/app/config/immich.json"

private val host = PublicHost("photos")

val ImmichOidcClient =
    OidcClient(
        clientId = sealed(OidcClientCredential.IMMICH_CLIENT_ID),
        clientName = "Immich",
        clientSecret = sealed(OidcClientCredential.IMMICH_CLIENT_SECRET_DIGEST),
        consentMode = "implicit",
        redirectUris = host.urls("/auth/login", "/user-settings") + "app.immich:///oauth-callback",
        scopes = listOf("openid", "profile", "email"),
        tokenEndpointAuthMethod = "client_secret_post",
    )

context(_: RootScope)
fun Immich(
    image: String,
    machineLearningImage: String,
    exporterImage: String,
    database: DatabaseServer<PostgresUser>,
    cache: ValkeyServer,
    sso: OidcProvider,
    mail: Mailer,
    crowdsec: CrowdsecLapi,
) =
    App("immich", Namespace.MEDIA) {
      val db = database.login(PostgresUser.IMMICH)

      // Immich's default machine-learning URL relies on this Service's name and port, so keep both.
      Service.exposing(
          Deployment("machine-learning") {
            strategy = DeploymentStrategy.RECREATE
            Container(machineLearningImage) {
              Port(3003)
              Mounts { AppData("ml-cache", at = "/cache") }
              Requests(cpu = "1000m", memory = "2Gi")
              Limits(cpu = "4000m", memory = "6Gi")
              ProbesWithStartup(http("/ping"))
            }
          }
      )

      val immich = Deployment {
        Container(image) {
          Port(2283)
          MetricsPort(8081)
          Env {
            Variables(
                "DB_HOSTNAME" to db.host,
                "DB_USERNAME" to db.username,
                "IMMICH_CONFIG_FILE" to CONFIG_FILE,
                // Immich 3.x passes its default host '::' to the metrics exporter, which builds the
                // invalid URL http://:::8081/ and answers 400 to every scrape. Fixed in 4.0: drop
                // this then.
                "IMMICH_HOST" to "0.0.0.0",
                "IMMICH_LOG_FORMAT" to "json",
                "IMMICH_TELEMETRY_INCLUDE" to "all",
                "REDIS_HOSTNAME" to cache.database(ValkeyDatabase.IMMICH).host,
            )
            DatabasePassword("DB_PASSWORD", db)
          }
          Mounts {
            ColdData("upload", at = "/usr/src/app/upload")
            Template(
                "immich.json",
                at = CONFIG_FILE,
                content = toJson(immichConfig(host, sso, mail)),
            ) {
              SealedSecret(ImmichSecret.entries)
            }
          }
          ProbesWithStartup(http("/api/server/ping"))
        }
      }

      val baseline = listOf(GeoBlock("ES", "CU"), crowdsec.Bouncer())
      // Exposed without Cloudflare's WAF in front, so /api/auth needs its own brute-force guard.
      val authRateLimit = RateLimit("auth", average = 2, burst = 5, period = 1.seconds)
      val server =
          IngressRoute.publishing(Service.exposing(immich), at = host, middlewares = baseline) {
            PathPrefix("/api/auth", middlewares = baseline + authRateLimit)
          }

      Exporter(exporterImage, port = 3000, probe = http("/metrics")) {
        Env {
          Variables("IMMICH_HOST" to server.clusterUrl())
          SealedSecret(ImmichExporterSecret.entries)
        }
      }
    }
