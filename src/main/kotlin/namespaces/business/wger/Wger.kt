package namespaces.business.wger

import dsl.AppScope
import dsl.argocd.PostSyncHook
import dsl.config.ConfigMap
import dsl.config.Resource
import dsl.config.get
import dsl.networking.Service
import dsl.pod.EnvScope
import dsl.pod.MountsScope
import dsl.pod.PodScope
import dsl.pod.emptyDir
import dsl.pod.http
import dsl.prometheus.Scrape
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.Deployment
import dsl.workloads.DeploymentStrategy
import dsl.workloads.Job
import namespaces.auth.authelia.Authelia
import namespaces.auth.authelia.OidcClient
import namespaces.auth.authelia.OidcClientCredential
import namespaces.auth.authelia.UsesSso
import namespaces.auth.authelia.sealed
import namespaces.databases.postgres.Postgres
import namespaces.databases.postgres.PostgresUser
import namespaces.databases.valkey.Valkey
import namespaces.databases.valkey.ValkeyDatabase
import namespaces.system.smtprelay.SmtpRelay
import platform.AppData
import platform.Cluster
import platform.ColdData
import platform.IngressRoute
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

/** Workout and nutrition tracker, with single sign-on through Authelia only. */
private const val IMAGE_GROUP = 1000

object Wger : NasApp("wger", Namespace.BUSINESS), UsesSso {
  /** Readable on purpose: an OIDC client id is no secret. */
  private const val CLIENT_ID = "wger"

  private val host = PublicHost("gym")
  private val api = service(80)

  override val oidcClients =
      listOf(
          OidcClient(
              clientId = CLIENT_ID,
              clientName = "wger",
              clientSecret = sealed(OidcClientCredential.WGER_CLIENT_SECRET_DIGEST),
              consentMode = "implicit",
              redirectUris = host.urls("/account/oidc/authelia/login/callback/"),
              scopes = listOf("openid", "profile", "email"),
              tokenEndpointAuthMethod = "client_secret_post",
          )
      )

  override fun AppScope.declare(cluster: Cluster) {
    val db = Postgres.login(PostgresUser.WGER)
    val mail = SmtpRelay.mailer
    val secret = SealedSecret(WgerSecret.entries)
    val dbPassword = SealedSecret(db.password())
    val cache = Valkey[ValkeyDatabase.WGER_CACHE]
    val valkeyPassword = SealedSecret(cache.password())
    val nginxConfig = ConfigMap("default.conf")
    val loginPage = ConfigMap("login.html")
    val customSettings = ConfigMap("custom.py")
    val ssoAdapter = ConfigMap("wger_sso_adapter.py")
    val provisionOidc = Resource("provision-oidc.py")

    // Every container running Django with these settings, the provisioning Job included.
    val djangoEnv: EnvScope.() -> Unit = {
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
          "OIDC_CLIENT_ID" to CLIENT_ID,
          "OIDC_SERVER_URL" to Authelia.provider.issuerUrl,
          // settings.custom opens only the social sign-up, so any Authelia user gets an
          // account on their first login; the local sign-up stays closed.
          "DJANGO_SETTINGS_MODULE" to "settings.custom",
          // The Authelia user the provisioning Job makes superuser.
          "OIDC_ADMIN_USERNAME" to "dani",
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
      Secret(valkeyPassword)
      Value("CELERY_BROKER", Valkey[ValkeyDatabase.WGER_CELERY_BROKER].url)
      Value("CELERY_BACKEND", Valkey[ValkeyDatabase.WGER_CELERY_BACKEND].url)
      Value("DJANGO_CACHE_LOCATION", cache.url)
      Timezone()
    }
    // Every container running Django loads settings.custom, which opens the sign-up to social
    // logins only (the local one stays closed through ALLOW_REGISTRATION) and links a login to
    // the local account with the same verified email instead of duplicating it. Its adapter is
    // a module of its own: settings cannot import it while they load.
    val djangoSettings: MountsScope.() -> Unit = {
      customSettings at "/home/wger/src/settings"
      ssoAdapter at "/home/wger/src"
    }

    val web = Deployment {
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
        StandardProbes(http("/"))
      }
      Container(Images.WGER) {
        Port("gunicorn", 8000)
        Scrape(8000, path = "/prometheus/metrics")
        Env(djangoEnv)
        Mounts {
          static at "/home/wger/static"
          emptyDir("gunicorn") at "/home/wger/.gunicorn"
          Tmp()
          ColdData("media") at "/home/wger/media"
          // The SSO-only login page, over the image's own.
          loginPage at "/home/wger/src/wger/core/templates/account"
          djangoSettings()
        }
        ProbesWithStartup(http("/api/v2/version/"))
      }
    }
    Service(api, exposing = web)
    IngressRoute(api, at = host)

    Deployment("celery-worker") {
      ReadImageHome()
      Container(Images.WGER) {
        Command("/start-worker")
        Env(djangoEnv)
        Mounts {
          Tmp()
          ColdData("media") at "/home/wger/media"
          djangoSettings()
        }
      }
    }
    Deployment("celery-beat") {
      // Two schedulers would launch every task twice.
      strategy = DeploymentStrategy.RECREATE
      ReadImageHome()
      Container(Images.WGER) {
        Command("/start-beat")
        Env(djangoEnv)
        Mounts {
          Tmp()
          AppData("celery-beat") at "/home/wger/beat"
          djangoSettings()
        }
      }
    }

    // The allauth SocialApp lives in Postgres, out of git: this idempotent script rebuilds it.
    // It also makes every local password unusable, which kills the local login and Django's
    // password reset, and promotes OIDC_ADMIN_USERNAME once that account exists (it is created
    // on its first OIDC login). The mounted files are published in the public manifests branch,
    // so these reasons live here and not in them.
    Job("provision-oidc") {
      PostSyncHook()
      ReadImageHome()
      Container(Images.WGER) {
        Command("python3", "manage.py", "shell", "-c", provisionOidc)
        Env {
          djangoEnv()
          WgerSecret.OIDC_CLIENT_SECRET.key from secret[WgerSecret.OIDC_CLIENT_SECRET]
        }
        Mounts {
          Tmp()
          djangoSettings()
        }
      }
    }
  }

  /**
   * The code lives in the home of the image's user, which only that user and its group can enter.
   */
  private fun PodScope.ReadImageHome() = SupplementalGroups(IMAGE_GROUP)
}
