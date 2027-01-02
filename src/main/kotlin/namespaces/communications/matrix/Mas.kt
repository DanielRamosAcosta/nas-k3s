package namespaces.communications.matrix

import dsl.AppScope
import dsl.config.ConfigMap
import dsl.config.SecretRef
import dsl.config.toYaml
import dsl.networking.Reaches
import dsl.networking.ServiceRef
import dsl.pod.Memory
import dsl.pod.Mi
import dsl.pod.http
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.Deployment
import dsl.workloads.Workload
import namespaces.auth.authelia.OidcProvider
import namespaces.auth.authelia.SsoApp
import namespaces.databases.DatabaseLogin
import platform.Internet
import platform.Port
import platform.PublicHost
import platform.StandardProbes
import versions.Images

internal const val MAS_PORT = 8080
// Not a secret, but it can never change: it is part of the redirect URI.
private const val AUTHELIA_PROVIDER_ID = "01MB0QH1RWZYHH4V09NZKVPAQN" // gitleaks:allow

internal val masHost = PublicHost("matrix-auth")
internal val masRedirectUris = masHost.urls("/upstream/callback/$AUTHELIA_PROVIDER_ID")

private const val CONFIG_DIR = "/config"
private const val SECRETS_DIR = "/secrets"
private const val SYNAPSE_SECRET_DIR = "/synapse"
private const val DATABASE_SECRET_DIR = "/database"

context(_: AppScope)
internal fun MasDeployment(
    database: DatabaseLogin,
    homeserver: ServiceRef,
    config: MasConfig,
    databasePassword: SecretRef,
    synapseSecret: SecretRef,
): Workload {
  val configFile = ConfigMap("mas.yaml", config.toYaml())
  val secrets = SealedSecret(MasSecret.entries, purpose = "mas")
  return Deployment("mas") {
    Reaches(database, homeserver, Internet.https)
    Container(Images.MATRIX_AUTHENTICATION_SERVICE) {
      Args("server")
      Port(MAS_PORT)
      Env { Value("MAS_CONFIG", "$CONFIG_DIR/${configFile.fileName}") }
      Mounts {
        configFile at CONFIG_DIR
        secrets at SECRETS_DIR
        synapseSecret at SYNAPSE_SECRET_DIR
        databasePassword at DATABASE_SECRET_DIR
      }
      Memory(typical = 64.Mi, max = 256.Mi)
      StandardProbes(http("/.well-known/openid-configuration"))
    }
  }
}

internal fun masConfig(
    database: DatabaseLogin,
    sso: OidcProvider,
    serverName: String,
    synapseUrl: String,
    scopes: List<String>,
) =
    MasConfig(
        http = MasHttp(publicBase = "${masHost.url}/", listeners = listOf(publicListener)),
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
                        clientId = SsoApp.MATRIX.clientId,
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

private val publicListener =
    MasListener(
        name = "web",
        resources =
            listOf("discovery", "human", "oauth", "compat", "graphql", "assets").map(::MasResource),
        binds = listOf(MasBind("[::]:$MAS_PORT")),
    )
