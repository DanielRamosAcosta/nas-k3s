package namespaces.communications.matrix

import dsl.AppScope
import dsl.config.ConfigMap
import dsl.config.ConfigMapRef
import dsl.config.SecretRef
import dsl.config.toYaml
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.CronJob
import dsl.workloads.Schedule
import namespaces.auth.authelia.OidcProvider
import namespaces.databases.DatabaseLogin
import platform.PublicHost
import versions.Images

internal const val MAS_CLIENT_ID = "matrix-authentication-service"
// Not a secret: it travels in the redirect URI.
private const val AUTHELIA_PROVIDER_ID = "01MB0QH1RWZYHH4V09NZKVPAQN" // gitleaks:allow

/** Where Matrix users log in: Matrix Authentication Service, which delegates to Authelia. */
internal val masHost = PublicHost("matrix-auth")
internal val masRedirectUris = masHost.urls("/upstream/callback/$AUTHELIA_PROVIDER_ID")

private const val CONFIG_DIR = "/config"
private const val SECRETS_DIR = "/secrets"
private const val SYNAPSE_SECRET_DIR = "/synapse"
private const val DATABASE_SECRET_DIR = "/database"

/**
 * Manual jobs that import Synapse's users and sessions into MAS, to trigger with `kubectl create
 * job --from`. They read the login provider from Synapse's own [homeserver] config.
 */
context(_: AppScope)
internal fun MigrationToMas(
    config: MasConfig,
    homeserver: ConfigMapRef,
    databasePassword: SecretRef,
    synapseDatabasePassword: SecretRef,
) {
  val masConfig = ConfigMap("mas.yaml", config.toYaml())
  val secrets = SealedSecret(MasSecret.entries, purpose = "mas")
  val synapseSecret = SealedSecret(MasSynapseSecret.entries, purpose = "mas-synapse")

  fun syn2mas(purpose: String, vararg command: String) =
      CronJob("syn2mas-$purpose", Schedule.manual) {
        Container(Images.MATRIX_AUTHENTICATION_SERVICE) {
          Args(
              "syn2mas",
              *command,
              "--config",
              "$CONFIG_DIR/${masConfig.fileName}",
              "--synapse-config",
              "$CONFIG_DIR/${homeserver.fileName}",
          )
          Env { "PGPASSWORD" from synapseDatabasePassword }
          Mounts {
            masConfig at CONFIG_DIR
            homeserver at CONFIG_DIR
            secrets at SECRETS_DIR
            synapseSecret at SYNAPSE_SECRET_DIR
            databasePassword at DATABASE_SECRET_DIR
          }
        }
      }

  syn2mas("check", "check")
  syn2mas("dry-run", "migrate", "--dry-run")
  syn2mas("migrate", "migrate")
}

internal fun masConfig(
    database: DatabaseLogin,
    sso: OidcProvider,
    serverName: String,
    synapseUrl: String,
    scopes: List<String>,
) =
    MasConfig(
        http = MasHttp(publicBase = "${masHost.url}/"),
        database =
            MasDatabase(
                host = database.host,
                username = database.username,
                passwordFile = "$DATABASE_SECRET_DIR/${database.password().key}",
                database = database.name,
            ),
        secrets =
            MasSecrets(
                encryptionFile = "$SECRETS_DIR/${MasSecret.ENCRYPTION.key}",
                keys = listOf(SigningKeyFile("$SECRETS_DIR/${MasSecret.RSA_KEY.key}")),
            ),
        // syn2mas insists on Synapse's hashing scheme even with the password login disabled.
        passwords =
            MasPasswords(
                enabled = false,
                schemes = listOf(PasswordScheme(1, "bcrypt", unicodeNormalization = true)),
            ),
        matrix =
            MasHomeserver(
                kind = "synapse",
                homeserver = serverName,
                endpoint = synapseUrl,
                secretFile = "$SYNAPSE_SECRET_DIR/${MasSynapseSecret.MAS_SHARED_SECRET.key}",
            ),
        upstreamOauth2 =
            UpstreamOauth2(
                listOf(
                    UpstreamProvider(
                        id = AUTHELIA_PROVIDER_ID,
                        synapseIdpId = "oidc-authelia",
                        humanName = "Authelia",
                        issuer = sso.issuerUrl,
                        clientId = MAS_CLIENT_ID,
                        clientSecretFile = "$SECRETS_DIR/${MasSecret.OIDC_CLIENT_SECRET.key}",
                        tokenEndpointAuthMethod = "client_secret_basic",
                        scope = scopes.joinToString(" "),
                        fetchUserinfo = true,
                        claimsImports =
                            ClaimsImports(
                                localpart = ClaimImport("require", "{{ user.preferred_username }}"),
                                displayname = ClaimImport("suggest", "{{ user.name }}"),
                                email = ClaimImport("suggest", "{{ user.email }}"),
                            ),
                    )
                )
            ),
    )
