package namespaces.media.grimmory

import dsl.AppScope
import dsl.config.ConfigMap
import dsl.networking.Reaches
import dsl.networking.Service
import dsl.pod.Gi
import dsl.pod.Memory
import dsl.pod.Mi
import dsl.pod.http
import dsl.sealedsecrets.SealedSecret
import dsl.traefik.PublishedPaths
import dsl.workloads.Deployment
import kotlin.time.Duration.Companion.minutes
import namespaces.auth.authelia.ClaimsPolicy
import namespaces.auth.authelia.OidcClient
import namespaces.auth.authelia.SsoApp
import namespaces.auth.authelia.UsesSso
import namespaces.databases.mariadb.MariaDb
import namespaces.databases.mariadb.MariaDbUser
import platform.Cluster
import platform.ColdData
import platform.IngressRoute
import platform.Internet
import platform.Namespace
import platform.NasApp
import platform.Port
import platform.ProbesWithStartup
import platform.PublicHost
import platform.Timezone
import platform.Tmp
import platform.Variables
import versions.Images

object Grimmory : NasApp("grimmory", Namespace.MEDIA), UsesSso {
  private val host = PublicHost("books")
  private val api = service(6060)

  override val oidcClients =
      listOf(
          OidcClient(
              app = SsoApp.GRIMMORY,
              clientName = "Grimmory",
              public = true,
              claimsPolicy =
                  ClaimsPolicy(
                      "grimmory",
                      idToken =
                          listOf("email", "email_verified", "preferred_username", "name", "groups"),
                  ),
              consentMode = "implicit",
              pkceChallengeMethod = "S256",
              redirectUris = host.urls("/oauth2-callback"),
              scopes = listOf("openid", "offline_access", "profile", "email", "groups"),
              grantTypes = listOf("authorization_code", "refresh_token"),
          )
      )

  override fun AppScope.declare(cluster: Cluster) {
    val db = MariaDb.login(MariaDbUser.GRIMMORY)
    val dbPassword = SealedSecret(db.password())
    val logback = ConfigMap("logback-spring.xml")
    val grimmory = Deployment {
      Reaches(db, Internet.https)
      Container(Images.GRIMMORY) {
        Port(6060)
        Command(
            "java",
            "--enable-native-access=ALL-UNNAMED",
            "--enable-preview",
            "-XX:-UseBASE64Intrinsics",
            "-jar",
            "/app/app.jar",
        )
        Env {
          Variables(
              "DATABASE_HOST" to db.host,
              "DATABASE_NAME" to db.name,
              "DATABASE_USERNAME" to db.username,
              "LOGGING_CONFIG" to "/config/logback-spring.xml",
          )
          "DATABASE_PASSWORD" from dbPassword
          Timezone()
        }
        Mounts {
          ColdData("data") at "/app/data"
          ColdData("books") at "/books"
          ColdData("bookdrop") at "/bookdrop"
          logback at "/config"
          Tmp()
        }
        ProbesWithStartup(http("/api/v1/healthcheck"), startupTimeout = 10.minutes)
        Memory(typical = 384.Mi, max = 3.Gi)
      }
    }
    Service(api, exposing = grimmory)
    IngressRoute(api, at = host, paths = PublishedPaths.allExcept("/api/v1/auth/login"))
  }
}
