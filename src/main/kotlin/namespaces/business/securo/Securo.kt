package namespaces.business.securo

import dsl.AppScope
import dsl.config.SecretRef
import dsl.networking.Reaches
import dsl.networking.Service
import dsl.pod.EnvScope
import dsl.pod.Gi
import dsl.pod.Memory
import dsl.pod.Mi
import dsl.pod.MountsScope
import dsl.pod.PodScope
import dsl.pod.emptyDir
import dsl.pod.http
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.Deployment
import dsl.workloads.DeploymentStrategy
import namespaces.auth.authelia.ADMINS_GROUP
import namespaces.auth.authelia.Authelia
import namespaces.auth.authelia.OidcClient
import namespaces.auth.authelia.OidcClientCredential
import namespaces.auth.authelia.SsoApp
import namespaces.auth.authelia.UsesSso
import namespaces.auth.authelia.sealed
import namespaces.databases.DatabaseLogin
import namespaces.databases.postgres.Postgres
import namespaces.databases.postgres.PostgresUser
import namespaces.databases.valkey.Valkey
import namespaces.databases.valkey.ValkeyDatabase
import namespaces.databases.valkey.ValkeyUrls
import platform.AppData
import platform.CLOUDFLARE_EDGES
import platform.Cluster
import platform.IngressRoute
import platform.Internet
import platform.Namespace
import platform.NasApp
import platform.Port
import platform.ProbesWithStartup
import platform.PublicHost
import platform.StandardProbes
import platform.Timezone
import platform.Tmp
import platform.Variables
import versions.Images

object Securo : NasApp("securo", Namespace.BUSINESS), UsesSso {
  private val scopes = listOf("openid", "profile", "email", "groups")

  private val host = PublicHost("finanzas")
  private val web = service(8080)
  private val api = service(8000, "backend")

  override val oidcClients =
      listOf(
          OidcClient(
              app = SsoApp.SECURO,
              clientName = "Securo",
              clientSecret = sealed(OidcClientCredential.SECURO_CLIENT_SECRET_DIGEST),
              consentMode = "implicit",
              pkceChallengeMethod = "S256",
              redirectUris = host.urls("/api/auth/oidc/callback"),
              scopes = scopes,
              tokenEndpointAuthMethod = "client_secret_post",
          )
      )

  private const val NGINX_CONFIG_DIR = "/etc/nginx/conf.d"

  override fun AppScope.declare(cluster: Cluster) {
    val db = Postgres.login(PostgresUser.SECURO)
    val secret = SealedSecret(SecuroSecret.entries)
    val dbPassword = SealedSecret(db.password())
    val valkey = Valkey[ValkeyDatabase.SECURO]

    val backendEnv: EnvScope.() -> Unit = { BackendEnv(db, secret, dbPassword) }
    val backendData: MountsScope.() -> Unit = {
      AppData("attachments") at "/app/data/attachments"
      AppData("backups") at "/app/data/backups"
      Tmp()
    }

    val backend =
        Deployment("backend") {
          Reaches(db, valkey, Internet.https)
          InitContainer("migrate", Images.SECURO_BACKEND) {
            Command("alembic", "upgrade", "head")
            Env(backendEnv)
            Memory(typical = 128.Mi, max = 512.Mi)
          }
          Container(Images.SECURO_BACKEND) {
            Port(8000)
            Env(backendEnv)
            Mounts(backendData)
            ProbesWithStartup(http("/api/health"))
            Memory(typical = 256.Mi, max = 1.Gi)
          }
        }
    Service(api, exposing = backend)

    Service(web, exposing = Frontend())
    IngressRoute(web, at = host)

    Deployment("celery-worker") {
      Reaches(db, valkey, Internet.https)
      WaitForSchema(backendEnv)
      Container(Images.SECURO_BACKEND) {
        Command("celery", "-A", "app.worker", "worker", "--loglevel=info", "--concurrency=2")
        Env(backendEnv)
        Mounts(backendData)
        Memory(typical = 384.Mi, max = 1.Gi)
      }
    }
    Deployment("celery-beat") {
      Reaches(db, valkey)
      strategy = DeploymentStrategy.RECREATE
      WaitForSchema(backendEnv)
      Container(Images.SECURO_BACKEND) {
        Command(
            "celery",
            "-A",
            "app.worker",
            "beat",
            "--loglevel=info",
            "--schedule=/tmp/celerybeat-schedule",
        )
        Env(backendEnv)
        Mounts { Tmp() }
        Memory(typical = 128.Mi, max = 512.Mi)
      }
    }
  }

  private fun AppScope.Frontend() = Deployment {
    val config = emptyDir("nginx-config")
    Reaches(api)
    InitContainer("render-config", Images.SECURO_FRONTEND) {
      Command("/docker-entrypoint.sh", "nginx", "-t")
      Env { Variables("BACKEND_URL" to api.url) }
      Mounts {
        config at NGINX_CONFIG_DIR
        Tmp()
      }
      Memory(typical = 32.Mi, max = 256.Mi)
    }
    Container(Images.SECURO_FRONTEND) {
      Port(8080)
      Command("nginx", "-g", "daemon off;")
      Mounts {
        Mount(config, at = NGINX_CONFIG_DIR, readOnly = true)
        Tmp()
      }
      Memory(typical = 32.Mi, max = 256.Mi)
      StandardProbes(http("/"))
    }
  }

  private fun PodScope.WaitForSchema(env: EnvScope.() -> Unit) =
      InitContainer("wait-for-schema", Images.SECURO_BACKEND) {
        Command("sh", "-c", "until alembic current --check-heads; do sleep 5; done")
        Env(env)
        Memory(typical = 128.Mi, max = 512.Mi)
      }

  private fun EnvScope.BackendEnv(db: DatabaseLogin, secret: SecretRef, dbPassword: SecretRef) {
    ConfigMap(
        "securo-backend-config-env",
        "FRONTEND_URL" to host.url,
        "DEFAULT_CURRENCY" to "EUR",
        // Also closes /api/setup/create-admin, which makes whoever calls it first the admin
        // while there are no users.
        "LOCAL_AUTH_ENABLED" to "false",
        "OIDC_ENABLED" to "true",
        "OIDC_PROVIDER_NAME" to "Authelia",
        "OIDC_DISCOVERY_URL" to Authelia.provider.discoveryUrl,
        "OIDC_CLIENT_ID" to SsoApp.SECURO.clientId,
        "OIDC_SCOPES" to scopes.joinToString(" "),
        "OIDC_SYNC_ROLES" to "true",
        "OIDC_ADMIN_ROLES" to ADMINS_GROUP,
        // Cloudflare, Traefik and the frontend's nginx.
        "TRUSTED_PROXY_HOPS" to 3,
        "TRUSTED_PROXY_NETWORKS" to (listOf("10.0.0.0/8") + CLOUDFLARE_EDGES).joinToString(","),
    )
    Secret(secret)
    "DB_PASSWORD" from dbPassword
    // Kubernetes expands $(DB_PASSWORD), which has to be declared before.
    Value(
        "DATABASE_URL",
        "postgresql+asyncpg://${db.username}:$(DB_PASSWORD)@${db.host}:${db.port}/${db.name}",
    )
    ValkeyUrls("REDIS_URL" to ValkeyDatabase.SECURO)
    Timezone()
  }
}
