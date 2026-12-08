package namespaces.media.immich

import dsl.App
import dsl.RootScope
import dsl.config.toJson
import dsl.networking.Service
import dsl.networking.ServiceRef
import dsl.pod.http
import dsl.sealedsecrets.SealedSecret
import dsl.traefik.IngressRoute
import dsl.traefik.RateLimit
import dsl.workloads.Deployment
import dsl.workloads.DeploymentStrategy
import kotlin.time.Duration.Companion.seconds
import namespaces.databases.DatabasePassword
import namespaces.databases.DatabaseServer
import namespaces.databases.postgres.PostgresUser
import namespaces.system.smtprelay.Mailer
import platform.App
import platform.AppData
import platform.ColdData
import platform.ConfigMap
import platform.CrowdsecBouncer
import platform.Exporter
import platform.GeoBlock
import platform.MetricsPort
import platform.Namespace
import platform.OidcProvider
import platform.Port
import platform.ProbesWithStartup
import platform.PublicHost
import platform.Template
import platform.publishing

private const val PORT = 2283
private const val CONFIG_FILE = "/app/config/immich.json"
private const val ML_CACHE = "/cache"

context(_: RootScope)
fun Immich(
    image: String,
    machineLearningImage: String,
    exporterImage: String,
    database: DatabaseServer<PostgresUser>,
    cache: ServiceRef,
    sso: OidcProvider,
    mail: Mailer,
) =
    App("immich", Namespace.MEDIA) {
      val host = PublicHost("photos")
      val db = database.login(PostgresUser.IMMICH)

      val machineLearning =
          Service.exposing(
              Deployment("machine-learning") {
                strategy = DeploymentStrategy.RECREATE
                Container(machineLearningImage) {
                  Port(3003)
                  Env { ConfigMap("TRANSFORMERS_CACHE" to ML_CACHE, "PYTHONUNBUFFERED" to 1) }
                  Mounts { AppData("ml-cache", at = ML_CACHE) }
                  Requests(cpu = "1000m", memory = "2Gi")
                  Limits(cpu = "4000m", memory = "6Gi")
                  ProbesWithStartup(http("/ping"))
                }
              }
          )

      val immich = Deployment {
        Container(image) {
          Port(PORT)
          MetricsPort(8081)
          Env {
            ConfigMap(
                "DB_HOSTNAME" to db.host,
                "DB_USERNAME" to db.username,
                "IMMICH_CONFIG_FILE" to CONFIG_FILE,
                "IMMICH_LOG_FORMAT" to "json",
                "IMMICH_PORT" to PORT,
                "IMMICH_TELEMETRY_INCLUDE" to "all",
                "REDIS_DBINDEX" to 0,
                "REDIS_HOSTNAME" to cache.host,
            )
            DatabasePassword("DB_PASSWORD", db)
          }
          Mounts {
            ColdData("upload", at = "/usr/src/app/upload")
            Template(
                "immich.json",
                at = CONFIG_FILE,
                content = toJson(immichConfig(host, sso, mail, machineLearning)),
            ) {
              SealedSecret(Secrets.immich)
            }
          }
          ProbesWithStartup(http("/api/server/ping"))
        }
      }

      val baseline = listOf(GeoBlock("ES", "CU"), CrowdsecBouncer())
      // Exposed without Cloudflare's WAF in front, so /api/auth needs its own brute-force guard.
      val authRateLimit = RateLimit("auth", average = 2, burst = 5, period = 1.seconds)
      val server =
          IngressRoute.publishing(Service.exposing(immich), at = host, middlewares = baseline) {
            PathPrefix("/api/auth", middlewares = baseline + authRateLimit)
          }

      Exporter(exporterImage, port = 3000, probe = http("/metrics")) {
        Env {
          ConfigMap("IMMICH_HOST" to server.clusterUrl())
          SealedSecret(Secrets.exporter, purpose = "exporter")
        }
      }
    }
