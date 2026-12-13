package namespaces.business.facturascripts

import dsl.RootScope
import dsl.config.Resource
import dsl.networking.Service
import dsl.pod.http
import dsl.traefik.IngressRoute
import dsl.workloads.CronJob
import dsl.workloads.Deployment
import dsl.workloads.Schedule
import namespaces.auth.authelia.OidcClient
import namespaces.auth.authelia.OidcClientCredential
import namespaces.auth.authelia.sealed
import namespaces.databases.DatabasePassword
import namespaces.databases.DatabaseServer
import namespaces.databases.postgres.PostgresUser
import platform.App
import platform.AppData
import platform.Namespace
import platform.Port
import platform.ProbesWithStartup
import platform.PublicHost
import platform.Template
import platform.Timezone
import platform.Variables
import platform.publishing

private val host = PublicHost("facturas")

val FacturaScriptsOidcClient =
    OidcClient(
        clientId = sealed(OidcClientCredential.FACTURASCRIPTS_CLIENT_ID),
        clientName = "FacturaScripts",
        clientSecret = sealed(OidcClientCredential.FACTURASCRIPTS_CLIENT_SECRET_DIGEST),
        consentMode = "implicit",
        requirePkce = true,
        pkceChallengeMethod = "S256",
        redirectUris = host.urls("/oidc/callback"),
        scopes = listOf("openid", "profile", "email"),
        userinfoSignedResponseAlg = "RS256",
    )

/** Invoicing and accounting. */
context(_: RootScope)
fun FacturaScripts(image: String, rsyncImage: String, database: DatabaseServer<PostgresUser>) =
    App("facturascripts", Namespace.BUSINESS) {
      val db = database.login(PostgresUser.FACTURASCRIPTS)
      val dbPasswordVariable = "FS_DB_PASS"
      val startScript = Resource("facturascripts.start.sh")
      val backupScript = Resource("facturascripts.myfiles-backup.sh")

      val facturascripts = Deployment {
        Container(image) {
          Port(80)
          Command("bash", "-c", startScript)
          Env {
            Variables("APACHE_RUN_USER" to "#1000", "APACHE_RUN_GROUP" to "#1000")
            Timezone()
          }
          Mounts {
            Template(
                "config.php",
                at = "/var/www/html/config.php",
                content = facturaScriptsConfig(db, dbPasswordVariable),
            ) {
              DatabasePassword(dbPasswordVariable, db)
            }
            AppData("plugins", at = "/var/www/html/Plugins")
            AppData("myfiles", at = "/var/www/html/MyFiles")
          }
          // Not /deploy, which the startup script replaces.
          ProbesWithStartup(http("/login"))
        }
      }
      IngressRoute.publishing(Service.exposing(facturascripts), at = host)

      // A daily copy of the documents on the slow disk.
      CronJob("myfiles-backup", Schedule.daily(hour = 3)) {
        RunAs(user = 1000, group = 1000)
        Container(rsyncImage) {
          Command("sh", "-c", backupScript)
          Mounts {
            AppData("myfiles", at = "/mnt/source", readOnly = true)
            HostPath("/cold-data/contabilidad", at = "/mnt/dest")
          }
        }
      }
    }
