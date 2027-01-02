package namespaces.business.facturascripts

import dsl.AppScope
import dsl.config.ConfigMap
import dsl.config.Resource
import dsl.networking.Reaches
import dsl.networking.Service
import dsl.pod.Memory
import dsl.pod.Mi
import dsl.pod.emptyDir
import dsl.pod.http
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.CronJob
import dsl.workloads.Deployment
import dsl.workloads.Schedule
import namespaces.auth.authelia.OidcClient
import namespaces.auth.authelia.OidcClientCredential
import namespaces.auth.authelia.SsoApp
import namespaces.auth.authelia.UsesSso
import namespaces.auth.authelia.sealed
import namespaces.databases.postgres.Postgres
import namespaces.databases.postgres.PostgresUser
import platform.AppData
import platform.Cluster
import platform.ColdData
import platform.IngressRoute
import platform.Internet
import platform.Namespace
import platform.NasApp
import platform.Port
import platform.ProbesWithStartup
import platform.PublicHost
import platform.RenderTemplates
import platform.Timezone
import platform.Tmp
import platform.at
import versions.Images

object FacturaScripts : NasApp("facturascripts", Namespace.BUSINESS), UsesSso {
  private const val DB_PASSWORD_VARIABLE = "FS_DB_PASS"

  private val host = PublicHost("facturas")
  private val api = service(80)

  override val oidcClients =
      listOf(
          OidcClient(
              app = SsoApp.FACTURASCRIPTS,
              clientName = "FacturaScripts",
              clientSecret = sealed(OidcClientCredential.FACTURASCRIPTS_CLIENT_SECRET_DIGEST),
              consentMode = "implicit",
              requirePkce = true,
              pkceChallengeMethod = "S256",
              redirectUris = host.urls("/oidc/callback"),
              scopes = listOf("openid", "profile", "email"),
              userinfoSignedResponseAlg = "RS256",
          )
      )

  /** Of Gmail, set in its own settings: the invoices leave from there and not from the relay. */
  private const val SMTPS_PORT = 465

  override fun AppScope.declare(cluster: Cluster) {
    val db = Postgres.login(PostgresUser.FACTURASCRIPTS)
    val dbPassword = SealedSecret(db.password())
    val secrets = SealedSecret(FacturaScriptsSecret.entries)
    val config = ConfigMap("config.php", facturaScriptsConfig(db, DB_PASSWORD_VARIABLE))
    val startScript = Resource("start.sh")
    val backupScript = Resource("myfiles-backup.sh")

    val facturascripts = Deployment {
      Reaches(db, Internet.https, Internet.tcp(SMTPS_PORT))
      val rendered =
          RenderTemplates(config) {
            DB_PASSWORD_VARIABLE from dbPassword
            Secret(secrets)
          }
      Container(Images.FACTURASCRIPTS) {
        Port(80)
        Command("bash", "-c", startScript)
        Env {
          Timezone()
        }
        Mounts {
          emptyDir("html") at "/var/www/html"
          emptyDir("run") at "/run/apache2"
          emptyDir("lock") at "/run/lock/apache2"
          Tmp()
          rendered[config] at "/var/www/html/config.php"
          AppData("plugins") at "/var/www/html/Plugins"
          AppData("myfiles") at "/var/www/html/MyFiles"
        }
        // Not /deploy, which the startup script replaces.
        ProbesWithStartup(http("/login"))
        Memory(typical = 64.Mi, max = 512.Mi)
      }
    }
    Service(api, exposing = facturascripts)
    IngressRoute(api, at = host)

    CronJob("myfiles-backup", Schedule.daily(hour = 3)) {
      Container(Images.RSYNC) {
        Command("sh", "-c", backupScript)
        Mounts {
          Mount(AppData("myfiles"), at = "/mnt/source", readOnly = true)
          ColdData("contabilidad") at "/mnt/dest"
        }
        Memory(typical = 32.Mi, max = 256.Mi)
      }
    }
  }
}
