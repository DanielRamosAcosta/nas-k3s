package namespaces.business.facturascripts

import dsl.AppScope
import dsl.config.ConfigMap
import dsl.config.Resource
import dsl.networking.Service
import dsl.pod.http
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.CronJob
import dsl.workloads.Deployment
import dsl.workloads.Schedule
import namespaces.auth.authelia.OidcClient
import namespaces.auth.authelia.OidcClientCredential
import namespaces.auth.authelia.UsesSso
import namespaces.auth.authelia.sealed
import namespaces.databases.postgres.Postgres
import namespaces.databases.postgres.PostgresUser
import platform.AppData
import platform.Cluster
import platform.IngressRoute
import platform.Namespace
import platform.NasApp
import platform.NasDirectory
import platform.Port
import platform.ProbesWithStartup
import platform.PublicHost
import platform.RenderTemplates
import platform.Timezone
import platform.Variables
import platform.at
import versions.Images

/** Invoicing and accounting. */
object FacturaScripts : NasApp("facturascripts", Namespace.BUSINESS), UsesSso {
  private const val DB_PASSWORD_VARIABLE = "FS_DB_PASS"

  private val host = PublicHost("facturas")
  private val api = service(80)

  override val oidcClients =
      listOf(
          OidcClient(
              clientId = "facturascripts",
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

  override fun AppScope.declare(cluster: Cluster) {
    val db = Postgres.login(PostgresUser.FACTURASCRIPTS)
    val dbPassword = SealedSecret(db.password())
    val config = ConfigMap("config.php", facturaScriptsConfig(db, DB_PASSWORD_VARIABLE))
    val startScript = Resource("start.sh")
    val backupScript = Resource("myfiles-backup.sh")

    val facturascripts = Deployment {
      val rendered = RenderTemplates(config) { DB_PASSWORD_VARIABLE from dbPassword }
      Container(Images.FACTURASCRIPTS) {
        Port(80)
        Command("bash", "-c", startScript)
        Env {
          Variables("APACHE_RUN_USER" to "#1000", "APACHE_RUN_GROUP" to "#1000")
          Timezone()
        }
        Mounts {
          rendered[config] at "/var/www/html/config.php"
          AppData("plugins") at "/var/www/html/Plugins"
          AppData("myfiles") at "/var/www/html/MyFiles"
        }
        // Not /deploy, which the startup script replaces.
        ProbesWithStartup(http("/login"))
      }
    }
    Service(api, exposing = facturascripts)
    IngressRoute(api, at = host)

    // A daily copy of the documents on the slow disk.
    CronJob("myfiles-backup", Schedule.daily(hour = 3)) {
      RunAs(user = 1000, group = 1000)
      Container(Images.RSYNC) {
        Command("sh", "-c", backupScript)
        Mounts {
          Mount(AppData("myfiles"), at = "/mnt/source", readOnly = true)
          NasDirectory("/cold-data/contabilidad") at "/mnt/dest"
        }
      }
    }
  }
}
