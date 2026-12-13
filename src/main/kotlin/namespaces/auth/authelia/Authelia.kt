package namespaces.auth.authelia

import dsl.RootScope
import dsl.config.Naming
import dsl.config.toYaml
import dsl.networking.Service
import dsl.pod.http
import dsl.prometheus.Scrape
import dsl.sealedsecrets.SealedSecret
import dsl.traefik.IngressRoute
import dsl.workloads.Deployment
import namespaces.databases.DatabasePassword
import namespaces.databases.DatabaseServer
import namespaces.databases.postgres.PostgresUser
import namespaces.system.smtprelay.Mailer
import platform.App
import platform.Namespace
import platform.Port
import platform.PublicHost
import platform.StandardProbes
import platform.Template
import platform.Variables
import platform.publishing

private const val CONFIG_DIR = "/config"
private const val USERS_FILE = "$CONFIG_DIR/users_database.yml"
private const val JWKS_DIR = "$CONFIG_DIR/secrets/oidc/jwks"

/** The NAS login: single sign-on for the apps, as their OpenID Connect provider. */
context(_: RootScope)
fun Authelia(
    image: String,
    database: DatabaseServer<PostgresUser>,
    mail: Mailer,
    clients: List<OidcClient>,
): OidcProvider =
    App("authelia", Namespace.AUTH) {
      val host = PublicHost("auth")
      val db = database.login(PostgresUser.AUTHELIA)
      val jwksKey = SealedSecret(AutheliaJwksKey.entries, purpose = "rsa-2048-key")
      val userPasswords = SealedSecret(AutheliaUserPassword.entries, purpose = "user-passwords")
      val config =
          autheliaConfig(
              host,
              db,
              mail,
              USERS_FILE,
              jwksKeyFile = "$JWKS_DIR/rsa.2048.key",
              clients,
          )

      val authelia = Deployment {
        Container(image) {
          Port(9091)
          Scrape(9959)
          Env {
            SealedSecret(AutheliaSecret.entries + OidcClientCredential.entries)
            DatabasePassword("AUTHELIA_STORAGE_POSTGRES_PASSWORD", db)
            Variables("X_AUTHELIA_CONFIG_FILTERS" to "template")
          }
          Mounts {
            File("configuration.yml", CONFIG_DIR, content = toYaml(config, Naming.SNAKE_CASE))
            Template(
                "users_database.yml",
                at = USERS_FILE,
                content = toYaml(usersDatabase(), Naming.SNAKE_CASE),
            ) {
              Secret(userPasswords)
            }
            File(jwksKey, JWKS_DIR)
          }
          StandardProbes(http("/api/health"))
        }
      }
      IngressRoute.publishing(Service.exposing(authelia), at = host)

      OidcProvider(host)
    }
