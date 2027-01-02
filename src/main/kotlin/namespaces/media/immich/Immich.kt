package namespaces.media.immich

import dsl.AppScope
import dsl.config.ConfigMap
import dsl.config.toJson
import dsl.networking.Reaches
import dsl.networking.Service
import dsl.pod.Gi
import dsl.pod.Limits
import dsl.pod.Memory
import dsl.pod.Requests
import dsl.pod.cores
import dsl.pod.http
import dsl.sealedsecrets.SealedSecret
import dsl.traefik.Middleware
import dsl.traefik.RateLimit
import dsl.workloads.Deployment
import dsl.workloads.DeploymentStrategy
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import namespaces.auth.authelia.Authelia
import namespaces.auth.authelia.OidcClient
import namespaces.auth.authelia.OidcClientCredential
import namespaces.auth.authelia.SsoApp
import namespaces.auth.authelia.UsesSso
import namespaces.auth.authelia.sealed
import namespaces.databases.postgres.Postgres
import namespaces.databases.postgres.PostgresUser
import namespaces.databases.valkey.Valkey
import namespaces.databases.valkey.ValkeyDatabase
import namespaces.system.crowdsec.Crowdsec
import namespaces.system.smtprelay.SmtpRelay
import platform.AppData
import platform.Cluster
import platform.ColdData
import platform.Exporter
import platform.GeoBlock
import platform.IngressRoute
import platform.Internet
import platform.MetricsPort
import platform.Namespace
import platform.NasApp
import platform.Port
import platform.ProbesWithStartup
import platform.PublicHost
import platform.RenderTemplates
import platform.Tmp
import platform.Variables
import platform.at
import versions.Images

object Immich : NasApp("immich", Namespace.MEDIA), UsesSso {
  private const val CONFIG_FILE = "/app/config/immich.json"

  private val host = PublicHost("photos", proxied = false)
  val api = service(2283)
  // Immich's default machine-learning URL relies on this Service's name and port, so keep both.
  private val machineLearning = service(3003, purpose = "machine-learning")

  private val oidcClient =
      OidcClient(
          app = SsoApp.IMMICH,
          clientName = "Immich",
          clientSecret = sealed(OidcClientCredential.IMMICH_CLIENT_SECRET_DIGEST),
          consentMode = "implicit",
          redirectUris =
              host.urls("/auth/login", "/user-settings") + "app.immich:///oauth-callback",
          scopes = listOf("openid", "profile", "email"),
          tokenEndpointAuthMethod = "client_secret_post",
      )

  override val oidcClients = listOf(oidcClient)

  override fun AppScope.declare(cluster: Cluster) {
    val db = Postgres.login(PostgresUser.IMMICH)
    val dbPassword = SealedSecret(db.password())
    val valkey = Valkey[ValkeyDatabase.IMMICH]
    val valkeyPassword = SealedSecret(valkey.password())
    val secrets = SealedSecret(ImmichSecret.entries)
    val config =
        ConfigMap(
            "immich.json",
            immichConfig(host, Authelia.provider, SmtpRelay.mailer, oidcClient.clientId).toJson(),
        )

    MachineLearning()

    val immich = Deployment {
      Reaches(db, valkey, machineLearning, SmtpRelay.mailer, Internet.https)
      strategy = DeploymentStrategy.RECREATE
      val rendered = RenderTemplates(config) { Secret(secrets) }
      Container(Images.IMMICH_SERVER) {
        Port(2283)
        MetricsPort(8081)
        Env {
          Variables(
              "DB_HOSTNAME" to db.host,
              "DB_USERNAME" to db.username,
              "IMMICH_CONFIG_FILE" to CONFIG_FILE,
              "IMMICH_LOG_FORMAT" to "json",
              "IMMICH_TELEMETRY_INCLUDE" to "all",
              "REDIS_HOSTNAME" to valkey.host,
              "REDIS_USERNAME" to valkey.username,
          )
          "DB_PASSWORD" from dbPassword
          "REDIS_PASSWORD" from valkeyPassword
        }
        Mounts {
          ColdData("upload") at "/usr/src/app/upload"
          AppData("cache") at "/cache"
          Tmp()
          rendered[config] at CONFIG_FILE
        }
        ProbesWithStartup(http("/api/server/ping"), startupTimeout = 30.minutes)
        Memory(typical = 1.Gi, max = 4.Gi)
      }
    }
    Service(api, exposing = immich)
    PublicRoute()

    Exporter(
        Images.IMMICH_EXPORTER,
        port = 3000,
        probe = http("/metrics"),
        pod = { Reaches(api) },
    ) {
      Env {
        Variables("IMMICH_HOST" to api.url)
        SealedSecret(ImmichExporterSecret.entries)
      }
    }
  }

  private fun AppScope.MachineLearning() {
    val ml =
        Deployment("machine-learning") {
          strategy = DeploymentStrategy.RECREATE
          Reaches(Internet.https)
          Container(Images.IMMICH_MACHINE_LEARNING) {
            Port(3003)
            Mounts {
              AppData("ml-cache") at "/cache"
              Tmp()
            }
            Requests(cpu = 1.cores, memory = 2.Gi)
            Limits(cpu = 4.cores, memory = 6.Gi)
            ProbesWithStartup(http("/ping"))
          }
        }
    Service(machineLearning, exposing = ml)
  }

  private fun AppScope.PublicRoute() {
    val geoBlock = Middleware(GeoBlock("ES", "CU"))
    val bouncer = Middleware(Crowdsec.lapi.bouncer)
    val baseline = listOf(geoBlock, bouncer)
    val authRateLimit =
        Middleware(
            RateLimit(average = 2, burst = 5, period = 1.seconds),
            purpose = "auth-ratelimit",
        )
    IngressRoute(api, at = host, middlewares = baseline) {
      PathPrefix("/api/auth", middlewares = baseline + authRateLimit)
    }
  }
}
