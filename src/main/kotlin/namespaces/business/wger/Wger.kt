package namespaces.business.wger

import dsl.AppScope
import dsl.argocd.PostSyncHook
import dsl.config.ConfigMap
import dsl.config.ConfigMapRef
import dsl.config.Resource
import dsl.config.SecretRef
import dsl.config.get
import dsl.networking.Reaches
import dsl.networking.Service
import dsl.pod.EnvScope
import dsl.pod.Gi
import dsl.pod.Memory
import dsl.pod.Mi
import dsl.pod.MountsScope
import dsl.pod.PodScope
import dsl.pod.SupplementalGroups
import dsl.pod.emptyDir
import dsl.pod.http
import dsl.prometheus.Scrape
import dsl.sealedsecrets.SealedSecret
import dsl.traefik.PublishedPaths
import dsl.workloads.Deployment
import dsl.workloads.DeploymentStrategy
import dsl.workloads.Job
import namespaces.auth.authelia.Authelia
import namespaces.auth.authelia.AutheliaUser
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
import namespaces.system.smtprelay.SmtpRelay
import platform.AppData
import platform.Cluster
import platform.ColdData
import platform.IngressRoute
import platform.Internet
import platform.Namespace
import platform.NasApp
import platform.NginxScratch
import platform.Port
import platform.ProbesWithStartup
import platform.PublicHost
import platform.StandardProbes
import platform.TIMEZONE
import platform.Timezone
import platform.Tmp
import versions.Images

private const val IMAGE_GROUP = 1000

/** What every container of the image shares. */
private class Django(val env: EnvScope.() -> Unit, val settings: MountsScope.() -> Unit)

object Wger : NasApp("wger", Namespace.BUSINESS), UsesSso {

  private val host = PublicHost("gym")
  private val api = service(80)

  override val oidcClients =
      listOf(
          OidcClient(
              app = SsoApp.WGER,
              clientName = "wger",
              clientSecret = sealed(OidcClientCredential.WGER_CLIENT_SECRET_DIGEST),
              consentMode = "implicit",
              redirectUris = host.urls("/account/oidc/authelia/login/callback/"),
              scopes = listOf("openid", "profile", "email"),
              tokenEndpointAuthMethod = "client_secret_post",
          )
      )

  override fun AppScope.declare(cluster: Cluster) {
    val secret = SealedSecret(WgerSecret.entries)
    val db = Postgres.login(PostgresUser.WGER)
    val django =
        Django(
            env = djangoEnv(db, secret, dbPassword = SealedSecret(db.password())),
            settings = djangoSettings(ConfigMap("custom.py"), ConfigMap("wger_sso_adapter.py")),
        )
    Web(db, django)
    Celery(db, django)
    ProvisionOidc(db, django, secret)
  }

  private fun AppScope.Web(db: DatabaseLogin, django: Django) {
    val valkey = Valkey[ValkeyDatabase.WGER_CACHE]
    val nginxConfig = ConfigMap("default.conf")
    val loginPage = ConfigMap("login.html")
    val web = Deployment {
      Reaches(db, valkey, SmtpRelay.mailer, Internet.https)
      val static = emptyDir("static")
      ReadImageHome()
      // First, so that the Service's first port is nginx's.
      Container("nginx", Images.NGINX) {
        Port(80)
        Mounts {
          nginxConfig at "/etc/nginx/conf.d"
          NginxScratch()
          Mount(static, at = "/wger/static", readOnly = true)
          Mount(ColdData("media"), at = "/wger/media", readOnly = true)
        }
        Memory(typical = 32.Mi, max = 256.Mi)
        StandardProbes(http("/"))
      }
      Container(Images.WGER) {
        Port("gunicorn", 8000)
        Scrape(8000, path = "/prometheus/metrics")
        Env(django.env)
        Mounts {
          static at "/home/wger/static"
          emptyDir("gunicorn") at "/home/wger/.gunicorn"
          Tmp()
          ColdData("media") at "/home/wger/media"
          loginPage at "/home/wger/src/wger/core/templates/account"
          django.settings(this)
        }
        ProbesWithStartup(http("/api/v2/version/"))
        Memory(typical = 256.Mi, max = 1.Gi)
      }
    }
    Service(api, exposing = web)
    IngressRoute(api, at = host, paths = PublishedPaths.allExcept("/prometheus/metrics"))
  }

  private fun AppScope.Celery(db: DatabaseLogin, django: Django) {
    val valkey = Valkey[ValkeyDatabase.WGER_CACHE]
    Deployment("celery-worker") {
      Reaches(db, valkey, SmtpRelay.mailer, Internet.https)
      ReadImageHome()
      Container(Images.WGER) {
        Command("/start-worker")
        Env(django.env)
        Mounts {
          Tmp()
          ColdData("media") at "/home/wger/media"
          django.settings(this)
        }
        Memory(typical = 128.Mi, max = 1.Gi)
      }
    }
    Deployment("celery-beat") {
      Reaches(db, valkey)
      strategy = DeploymentStrategy.RECREATE
      ReadImageHome()
      Container(Images.WGER) {
        Command("/start-beat")
        Env(django.env)
        Mounts {
          Tmp()
          AppData("celery-beat") at "/home/wger/beat"
          django.settings(this)
        }
        Memory(typical = 128.Mi, max = 512.Mi)
      }
    }
  }

  private fun AppScope.ProvisionOidc(db: DatabaseLogin, django: Django, secret: SecretRef) {
    val valkey = Valkey[ValkeyDatabase.WGER_CACHE]
    val provisionOidc = Resource("provision-oidc.py")
    Job("provision-oidc") {
      PostSyncHook()
      Reaches(db, valkey)
      ReadImageHome()
      Container(Images.WGER) {
        Command("python3", "manage.py", "shell", "-c", provisionOidc)
        Env {
          django.env(this)
          WgerSecret.OIDC_CLIENT_SECRET.key from secret[WgerSecret.OIDC_CLIENT_SECRET]
        }
        Mounts {
          Tmp()
          django.settings(this)
        }
        Memory(typical = 128.Mi, max = 512.Mi)
      }
    }
  }

  private fun djangoEnv(
      db: DatabaseLogin,
      secret: SecretRef,
      dbPassword: SecretRef,
  ): EnvScope.() -> Unit = {
    val mail = SmtpRelay.mailer
    ConfigMap(
        "wger-config-env",
        // Our uid has no home of its own, and the libraries live in the one of the image's user.
        "HOME" to "/home/wger",
        "TIME_ZONE" to TIMEZONE,
        "SITE_URL" to host.url,
        "CSRF_TRUSTED_ORIGINS" to host.url,
        "X_FORWARDED_PROTO_HEADER_SET" to "True",
        // Cloudflare, Traefik and the nginx sidecar: DRF takes the client IP from
        // X-Forwarded-For[-3].
        "NUMBER_OF_PROXIES" to 3,
        "ALLOW_REGISTRATION" to "False",
        "ALLOW_GUEST_USERS" to "False",
        "DJANGO_DEBUG" to "False",
        "DJANGO_DB_ENGINE" to "django.db.backends.postgresql",
        "DJANGO_DB_HOST" to db.host,
        "DJANGO_DB_DATABASE" to db.name,
        "DJANGO_DB_USER" to db.username,
        "DJANGO_PERFORM_MIGRATIONS" to "True",
        "WGER_USE_GUNICORN" to "True",
        "USE_CELERY" to "True",
        "CELERY_WORKER_CONCURRENCY" to 2,
        "DJANGO_CACHE_BACKEND" to "django_redis.cache.RedisCache",
        "DJANGO_CACHE_CLIENT_CLASS" to "django_redis.client.DefaultClient",
        "SYNC_EXERCISES_CELERY" to "True",
        "EXPOSE_PROMETHEUS_METRICS" to "True",
        "WGER_SOCIAL_PROVIDERS" to "openid_connect",
        "OIDC_CLIENT_ID" to SsoApp.WGER.clientId,
        "OIDC_SERVER_URL" to Authelia.provider.issuerUrl,
        // Opens only the social sign-up; the local one stays closed.
        "DJANGO_SETTINGS_MODULE" to "settings.custom",
        "OIDC_ADMIN_USERNAME" to AutheliaUser.DANI.username,
        "ENABLE_EMAIL" to "True",
        "EMAIL_HOST" to mail.host,
        "EMAIL_PORT" to mail.port,
        "EMAIL_HOST_USER" to "",
        "EMAIL_HOST_PASSWORD" to "",
        "EMAIL_USE_TLS" to "False",
        "FROM_EMAIL" to mail.sender,
    )
    // allauth reads the client secret from the row the provisioning Job writes, so only
    // that Job gets it.
    Secret(secret, keys = WgerSecret.entries.map { it.key } - WgerSecret.OIDC_CLIENT_SECRET.key)
    "DJANGO_DB_PASSWORD" from dbPassword
    ValkeyUrls(
        "CELERY_BROKER" to ValkeyDatabase.WGER_CELERY_BROKER,
        "CELERY_BACKEND" to ValkeyDatabase.WGER_CELERY_BACKEND,
        "DJANGO_CACHE_LOCATION" to ValkeyDatabase.WGER_CACHE,
    )
    Timezone()
  }

  private fun djangoSettings(
      customSettings: ConfigMapRef,
      ssoAdapter: ConfigMapRef,
  ): MountsScope.() -> Unit = {
    customSettings at "/home/wger/src/settings"
    ssoAdapter at "/home/wger/src"
  }

  private fun PodScope.ReadImageHome() = SupplementalGroups(IMAGE_GROUP)
}
