package namespaces.media.immich

import dsl.App
import dsl.Namespace
import dsl.RootScope
import dsl.networking.CrowdsecBouncer
import dsl.networking.GeoBlock
import dsl.networking.IngressRoute
import dsl.networking.RateLimit
import dsl.networking.ServiceFor
import dsl.networking.ServiceRef
import dsl.pod.http
import dsl.workloads.Deployment
import dsl.workloads.DeploymentStrategy
import dsl.workloads.Exporter
import kotlin.time.Duration.Companion.seconds
import namespaces.databases.DatabasePassword
import namespaces.databases.postgres.PostgresUser

private const val HOST = "photos.danielramos.me"
private const val PORT = 2283
private const val CONFIG_FILE = "/app/config/immich.json"
private const val ML_CACHE = "/cache"

context(_: RootScope)
fun Immich(
    image: String,
    machineLearningImage: String,
    exporterImage: String,
    database: ServiceRef,
    cache: ServiceRef,
) =
    App("immich", Namespace.MEDIA) {
      val user = PostgresUser.IMMICH
      val immich = Deployment {
        Container(image) {
          Port(PORT)
          MetricsPort(8081)
          Env {
            ConfigMap(
                "DB_HOSTNAME" to database.host,
                "DB_USERNAME" to user.role,
                "IMMICH_CONFIG_FILE" to CONFIG_FILE,
                "IMMICH_LOG_FORMAT" to "json",
                "IMMICH_PORT" to PORT,
                "IMMICH_TELEMETRY_INCLUDE" to "all",
                "REDIS_DBINDEX" to 0,
                "REDIS_HOSTNAME" to cache.host,
            )
            DatabasePassword("DB_PASSWORD", user)
          }
          Mounts {
            HostPath("/cold-data/immich/upload", at = "/usr/src/app/upload")
            Template("immich.json", at = CONFIG_FILE) { SealedSecret(Secrets.immich) }
          }
          ProbesWithStartup(http("/api/server/ping"))
        }
      }

      val baseline = listOf(GeoBlock("ES", "CU"), CrowdsecBouncer())
      // Exposed without Cloudflare's WAF in front, so /api/auth needs its own brute-force guard.
      val authRateLimit = RateLimit("auth", average = 2, burst = 5, period = 1.seconds)
      val immichService = ServiceFor(immich)
      IngressRoute(immichService, HOST, middlewares = baseline) {
        PathPrefix("/api/auth", middlewares = baseline + authRateLimit)
      }

      val machineLearning =
          Deployment("machine-learning") {
            strategy = DeploymentStrategy.RECREATE
            // Service links would inject IMMICH_* variables (IMMICH_PORT=tcp://…) that Immich reads
            // as its own settings.
            enableServiceLinks = false
            Container(machineLearningImage) {
              Port(3003)
              Env { ConfigMap("TRANSFORMERS_CACHE" to ML_CACHE, "PYTHONUNBUFFERED" to 1) }
              Mounts { HostPath("/data/immich/ml-cache", at = ML_CACHE) }
              Requests(cpu = "1000m", memory = "2Gi")
              Limits(cpu = "4000m", memory = "6Gi")
              ProbesWithStartup(http("/ping"))
            }
          }
      ServiceFor(machineLearning)

      Exporter(exporterImage, port = 3000, healthPath = "/metrics") {
        Env {
          ConfigMap("IMMICH_HOST" to immichService.url())
          SealedSecret(Secrets.exporter, purpose = "exporter")
        }
      }
    }
