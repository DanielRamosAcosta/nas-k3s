package namespaces.business.wger

import dsl.RootScope
import dsl.argocd.PostSyncHook
import dsl.config.Resource
import dsl.networking.Service
import dsl.pod.EnvScope
import dsl.pod.MountsScope
import dsl.pod.emptyDir
import dsl.pod.http
import dsl.prometheus.Scrape
import dsl.sealedsecrets.SealedSecret
import dsl.traefik.IngressRoute
import dsl.workloads.Deployment
import dsl.workloads.Job
import namespaces.auth.authelia.OidcClient
import namespaces.auth.authelia.OidcClientCredential
import namespaces.auth.authelia.OidcProvider
import namespaces.auth.authelia.sealed
import namespaces.databases.DatabaseServer
import namespaces.databases.PasswordSecret
import namespaces.databases.postgres.PostgresUser
import namespaces.databases.valkey.ValkeyDatabase
import namespaces.databases.valkey.ValkeyServer
import namespaces.system.smtprelay.Mailer
import platform.App
import platform.AppData
import platform.ColdData
import platform.Namespace
import platform.Port
import platform.ProbesWithStartup
import platform.PublicHost
import platform.StandardProbes
import platform.TIMEZONE
import platform.Timezone
import platform.publishing

private val host = PublicHost("gym")

/** Readable on purpose: an OIDC client id is no secret. */
private const val CLIENT_ID = "wger"

val WgerOidcClient =
    OidcClient(
        clientId = CLIENT_ID,
        clientName = "wger",
        clientSecret = sealed(OidcClientCredential.WGER_CLIENT_SECRET_DIGEST),
        consentMode = "implicit",
        redirectUris = host.urls("/account/oidc/authelia/login/callback/"),
        scopes = listOf("openid", "profile", "email"),
        tokenEndpointAuthMethod = "client_secret_post",
    )

/** Workout and nutrition tracker, with single sign-on through Authelia only. */
context(_: RootScope)
fun Wger(
    image: String,
    nginxImage: String,
    database: DatabaseServer<PostgresUser>,
    cache: ValkeyServer,
    mail: Mailer,
    sso: OidcProvider,
) =
    App("wger", Namespace.BUSINESS) {
      val db = database.login(PostgresUser.WGER)
      val secret = SealedSecret(WgerSecret.entries)
      val dbPassword = db.PasswordSecret(key = "DJANGO_DB_PASSWORD")
      val provisionOidc = Resource("wger.provision-oidc.py")

      // Every container running Django with these settings, the provisioning Job included.
      val djangoEnv: EnvScope.() -> Unit = {
        ConfigMap(
            "wger-config-env",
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
            "CELERY_BROKER" to cache.database(ValkeyDatabase.WGER_CELERY_BROKER).url,
            "CELERY_BACKEND" to cache.database(ValkeyDatabase.WGER_CELERY_BACKEND).url,
            "DJANGO_CACHE_BACKEND" to "django_redis.cache.RedisCache",
            "DJANGO_CACHE_LOCATION" to cache.database(ValkeyDatabase.WGER_CACHE).url,
            "DJANGO_CACHE_CLIENT_CLASS" to "django_redis.client.DefaultClient",
            "SYNC_EXERCISES_CELERY" to "True",
            "EXPOSE_PROMETHEUS_METRICS" to "True",
            "WGER_SOCIAL_PROVIDERS" to "openid_connect",
            "OIDC_CLIENT_ID" to CLIENT_ID,
            "OIDC_SERVER_URL" to sso.issuerUrl,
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
        Secret(dbPassword)
        Timezone()
      }
      // Every container running Django loads settings.custom, which opens the sign-up to social
      // logins only (the local one stays closed through ALLOW_REGISTRATION) and links a login to
      // the local account with the same verified email instead of duplicating it. Its adapter is
      // a module of its own: settings cannot import it while they load.
      val djangoSettings: MountsScope.() -> Unit = {
        File("custom.py", "/home/wger/src/settings")
        File("wger_sso_adapter.py", "/home/wger/src")
      }

      val web = Deployment {
        val static = emptyDir("static")
        // First, so that the Service's first port is nginx's.
        Container("nginx", nginxImage) {
          Port(80)
          Mounts {
            File("default.conf", "/etc/nginx/conf.d")
            Volume(static, at = "/wger/static", readOnly = true)
            ColdData("media", at = "/wger/media", readOnly = true)
          }
          StandardProbes(http("/"))
        }
        Container(image) {
          Port("gunicorn", 8000)
          Scrape(8000, path = "/prometheus/metrics")
          Env(djangoEnv)
          Mounts {
            Volume(static, at = "/home/wger/static")
            ColdData("media", at = "/home/wger/media")
            // The SSO-only login page, over the image's own.
            File("login.html", "/home/wger/src/wger/core/templates/account")
            djangoSettings()
          }
          ProbesWithStartup(http("/api/v2/version/"))
        }
      }
      IngressRoute.publishing(Service.exposing(web), at = host)

      Deployment("celery-worker") {
        Container(image) {
          Command("/start-worker")
          Env(djangoEnv)
          Mounts {
            ColdData("media", at = "/home/wger/media")
            djangoSettings()
          }
        }
      }
      Deployment("celery-beat") {
        Container(image) {
          Command("/start-beat")
          Env(djangoEnv)
          Mounts {
            AppData("celery-beat", at = "/home/wger/beat")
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
        Container(image) {
          Command("python3", "manage.py", "shell", "-c", provisionOidc)
          Env {
            djangoEnv()
            Secret(WgerSecret.OIDC_CLIENT_SECRET.key, secret, WgerSecret.OIDC_CLIENT_SECRET.key)
          }
          Mounts { djangoSettings() }
        }
      }
    }
