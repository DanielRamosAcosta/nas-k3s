package namespaces.auth.authelia

import dsl.AppScope
import dsl.config.ConfigMap
import dsl.config.toYaml
import dsl.networking.Reaches
import dsl.networking.Service
import dsl.pod.Memory
import dsl.pod.Mi
import dsl.pod.http
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.Deployment
import namespaces.databases.postgres.Postgres
import namespaces.databases.postgres.PostgresUser
import namespaces.system.smtprelay.SmtpRelay
import platform.Cluster
import platform.IngressRoute
import platform.Internet
import platform.MetricsPort
import platform.Namespace
import platform.NasApp
import platform.Port
import platform.PublicHost
import platform.RenderTemplates
import platform.StandardProbes
import platform.Variables
import platform.at
import versions.Images

private const val CONFIG_DIR = "/config"
private const val USERS_FILE = "$CONFIG_DIR/users_database.yml"
private const val JWKS_DIR = "$CONFIG_DIR/secrets/oidc/jwks"

object Authelia : NasApp("authelia", Namespace.AUTH) {
  val host = PublicHost("auth")
  val provider = OidcProvider(host)
  private val api = service(9091)

  /** It checks its clock on start: the one-time codes and the tokens depend on it. */
  private const val NTP_PORT = 123

  override fun AppScope.declare(cluster: Cluster) {
    val db = Postgres.login(PostgresUser.AUTHELIA)
    val dbPassword = SealedSecret(db.password())
    val clients = cluster.all<UsesSso>().flatMap { it.oidcClients }.sortedBy { it.clientName }
    val jwksKey = SealedSecret(AutheliaJwksKey.entries, purpose = "rsa-2048-key")
    val userPasswords =
        SealedSecret(AutheliaUser.entries.map { it.password }, purpose = "user-passwords")
    val userProfiles =
        SealedSecret(AutheliaUser.entries.flatMap { it.profile }, purpose = "user-profiles")
    val config =
        ConfigMap(
            "configuration.yml",
            autheliaConfig(
                    host,
                    db,
                    SmtpRelay.mailer,
                    USERS_FILE,
                    jwksKeyFile = "$JWKS_DIR/rsa.2048.key",
                    clients,
                    grants = AutheliaUser.entries.associate { it.username to it.apps },
                )
                .toYaml(),
        )
    val users = ConfigMap("users_database.yml", usersDatabase().toYaml())

    val authelia = Deployment {
      Reaches(db, SmtpRelay.mailer, Internet.udp(NTP_PORT))
      val rendered =
          RenderTemplates(users) {
            Secret(userPasswords)
            Secret(userProfiles)
          }
      Container(Images.AUTHELIA) {
        Port(9091)
        MetricsPort(9959)
        Env {
          SealedSecret(AutheliaSecret.entries + OidcClientCredential.entries)
          "AUTHELIA_STORAGE_POSTGRES_PASSWORD" from dbPassword
          Variables("X_AUTHELIA_CONFIG_FILTERS" to "template")
        }
        Mounts {
          config at CONFIG_DIR
          rendered[users] at USERS_FILE
          jwksKey at JWKS_DIR
        }
        Memory(typical = 64.Mi, max = 512.Mi)
        StandardProbes(http("/api/health"))
      }
    }
    Service(api, exposing = authelia)
    IngressRoute(api, at = host)
  }
}
