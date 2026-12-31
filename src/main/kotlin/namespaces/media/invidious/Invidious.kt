package namespaces.media.invidious

import dsl.AppScope
import dsl.config.ConfigMap
import dsl.config.get
import dsl.config.toJson
import dsl.networking.Service
import dsl.pod.tcp
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.Deployment
import namespaces.databases.postgres.Postgres
import namespaces.databases.postgres.PostgresUser
import platform.AppData
import platform.Cluster
import platform.IngressRoute
import platform.Namespace
import platform.NasApp
import platform.Port
import platform.PublicHost
import platform.RenderTemplates
import platform.StandardProbes
import platform.Tmp
import platform.at
import versions.Images

object Invidious : NasApp("invidious", Namespace.MEDIA) {
  private const val DB_PASSWORD_VARIABLE = "DB_PASSWORD"

  private val host = PublicHost("invidious")
  private val api = service(3000)
  private val companion = service(8282, purpose = "companion")

  override fun AppScope.declare(cluster: Cluster) {
    val db = Postgres.login(PostgresUser.INVIDIOUS)
    val dbPassword = SealedSecret(db.password())
    val secret = SealedSecret(InvidiousSecret.entries)
    val config =
        ConfigMap(
            "config.json",
            invidiousConfig(db, DB_PASSWORD_VARIABLE, host, companion).toJson(),
        )

    val companionDeployment =
        Deployment("companion") {
          Container(Images.INVIDIOUS_COMPANION) {
            Port(8282)
            // Shared with Invidious, which owns it: both sides must hold the same key.
            Env { "SERVER_SECRET_KEY" from secret[InvidiousSecret.INVIDIOUS_COMPANION_KEY] }
            Mounts {
              AppData("companion-cache") at "/var/tmp/youtubei.js"
              // Where it unpacks its workers.
              Tmp()
            }
            StandardProbes(tcp())
          }
        }
    Service(companion, exposing = companionDeployment)

    val invidious = Deployment {
      val rendered =
          RenderTemplates(config) {
            Secret(secret)
            DB_PASSWORD_VARIABLE from dbPassword
          }
      Container(Images.INVIDIOUS) {
        Port(3000)
        Mounts { rendered[config] at "/invidious/config/config.yml" }
        StandardProbes(tcp())
      }
    }
    Service(api, exposing = invidious)
    IngressRoute(api, at = host)
  }
}
