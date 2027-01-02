package namespaces.communications.matrix

import dsl.AppScope
import dsl.config.ConfigMap
import dsl.config.SecretRef
import dsl.config.toYaml
import dsl.networking.Reaches
import dsl.networking.Service
import dsl.networking.ServiceRef
import dsl.pod.Gi
import dsl.pod.Memory
import dsl.pod.Mi
import dsl.pod.http
import dsl.pod.tcp
import dsl.sealedsecrets.SealedSecret
import dsl.traefik.PublishedPaths
import dsl.workloads.Deployment
import dsl.workloads.DeploymentStrategy
import namespaces.auth.authelia.Authelia
import namespaces.auth.authelia.AutheliaUser
import namespaces.auth.authelia.OidcClient
import namespaces.auth.authelia.OidcClientCredential
import namespaces.auth.authelia.SsoApp
import namespaces.auth.authelia.UsesSso
import namespaces.auth.authelia.sealed
import namespaces.databases.DatabaseLogin
import namespaces.databases.postgres.Postgres
import namespaces.databases.postgres.PostgresUser
import platform.Cluster
import platform.ColdData
import platform.IngressRoute
import platform.Internet
import platform.MetricsPort
import platform.Namespace
import platform.NasApp
import platform.Port
import platform.ProbesWithStartup
import platform.PublicHost
import platform.RenderTemplates
import platform.StandardProbes
import platform.Tmp
import platform.at
import platform.templateVar
import versions.Images

private val host = PublicHost("matrix")
private val scopes = listOf("openid", "profile", "email")
private const val BRIDGE_PORT = 29318

/** Synapse also serves its admin API and the one MAS calls, which stay inside the cluster. */
private val clientPaths = PublishedPaths.only("/_matrix", "/_synapse/client", "/.well-known/matrix")

object Matrix : NasApp("matrix", Namespace.COMMUNICATIONS), UsesSso {
  private val synapse = service(8008, purpose = "synapse")
  private val mas = service(MAS_PORT, purpose = "mas")
  private val bridge = service(BRIDGE_PORT, purpose = "mautrix-whatsapp")

  override val oidcClients =
      listOf(
          OidcClient(
              app = SsoApp.MATRIX,
              clientName = "Matrix Authentication Service",
              clientSecret =
                  sealed(OidcClientCredential.MATRIX_AUTHENTICATION_SERVICE_CLIENT_SECRET_DIGEST),
              consentMode = "implicit",
              pkceChallengeMethod = "S256",
              redirectUris = masRedirectUris,
              scopes = scopes,
          ),
      )

  override fun AppScope.declare(cluster: Cluster) {
    val tokens = SealedSecret(WhatsappAppserviceToken.entries, purpose = "whatsapp-appservice")
    val masSecret = SealedSecret(MasSynapseSecret.entries, purpose = "mas-synapse")

    Synapse(tokens, masSecret)

    val masDb = Postgres.login(PostgresUser.MAS)
    val masDeployment =
        MasDeployment(
            masDb,
            synapse,
            masConfig(masDb, Authelia.provider, serverName = host.name, synapse.url, scopes),
            databasePassword = SealedSecret(masDb.password(purpose = "mas-shared")),
            synapseSecret = masSecret,
        )
    Service(mas, exposing = masDeployment)
    IngressRoute(mas, at = masHost)

    WhatsappBridge(tokens)
  }

  private fun AppScope.Synapse(tokens: SecretRef, masSecret: SecretRef) {
    val db = Postgres.login(PostgresUser.SYNAPSE)
    val secretFiles = SealedSecret(SynapseSecret.entries, purpose = "synapse")
    val signingKey = SealedSecret(SynapseSigningKey.entries, purpose = "signing-key")
    val dbPassword = SealedSecret(db.password(purpose = "synapse-shared"))
    val homeserver =
        ConfigMap(
            "homeserver.yaml",
            homeserverConfig(db, mas.url, secretsDir = "/secrets").toYaml(),
        )
    val registration = ConfigMap("registration.yaml", registration(bridge.url).toYaml())
    val deployment =
        Deployment("synapse") {
          Reaches(db, mas, bridge, Internet.https)
          strategy = DeploymentStrategy.RECREATE
          val rendered = RenderTemplates(registration) { Secret(tokens) }
          Container(Images.SYNAPSE) {
            Port(8008)
            MetricsPort(9090)
            Env {
              Value("SYNAPSE_CONFIG_PATH", "/config/homeserver.yaml")
              "PGPASSWORD" from dbPassword
            }
            Mounts {
              homeserver at "/config"
              secretFiles at "/secrets"
              signingKey at "/keys"
              masSecret at MAS_SECRET_DIR
              rendered[registration] at REGISTRATION_FILE
              ColdData("media") at "/media"
              Tmp()
            }
            ProbesWithStartup(http("/_matrix/client/versions"))
            Memory(typical = 192.Mi, max = 1.Gi)
          }
        }
    Service(synapse, exposing = deployment)
    IngressRoute(synapse, at = host, paths = clientPaths) {
      PathRegexp("^/_matrix/client/[^/]+/(login|logout|refresh)", to = mas)
    }
  }

  private fun AppScope.WhatsappBridge(tokens: SecretRef) {
    val db = Postgres.login(PostgresUser.MAUTRIXWHATSAPP)
    val secret = SealedSecret(MautrixWhatsappSecret.entries, purpose = "mautrix-whatsapp")
    val dbPassword = SealedSecret(db.password(purpose = "mautrix-whatsapp-shared"))
    val config = ConfigMap("config.yaml", bridgeConfig(db, synapse, bridge).toYaml())
    val deployment =
        Deployment("mautrix-whatsapp") {
          Reaches(db, synapse, Internet.https)
          strategy = DeploymentStrategy.RECREATE
          val rendered =
              RenderTemplates(config) {
                Secret(secret)
                BRIDGE_DB_PASSWORD from dbPassword
                Secret(tokens)
              }
          Container(Images.MAUTRIX_WHATSAPP) {
            // Not the image's entrypoint, which needs a writable config. -n keeps the config as is.
            Command("/usr/bin/mautrix-whatsapp", "-n")
            Port("appservice", BRIDGE_PORT)
            Mounts {
              rendered[config] at "/data/config.yaml"
              Tmp()
            }
            Memory(typical = 32.Mi, max = 512.Mi)
            StandardProbes(tcp())
          }
        }
    Service(bridge, exposing = deployment)
  }
}

private const val BRIDGE_DB_PASSWORD = "DB_PASSWORD"

private fun bridgeConfig(database: DatabaseLogin, synapse: ServiceRef, bridge: ServiceRef) =
    BridgeConfig(
        homeserver = BridgeHomeserver(address = synapse.url, domain = host.name),
        appservice =
            BridgeAppservice(
                address = bridge.url,
                hostname = "0.0.0.0",
                asToken = templateVar(WhatsappAppserviceToken.AS_TOKEN),
                hsToken = templateVar(WhatsappAppserviceToken.HS_TOKEN),
            ),
        database =
            BridgeDatabase(
                "postgres://${database.username}:${templateVar(BRIDGE_DB_PASSWORD)}@" +
                    "${database.host}/${database.name}?sslmode=disable"
            ),
        bridge =
            BridgeSettings(
                permissions = mapOf("@${AutheliaUser.DANI.username}:${host.name}" to "admin")
            ),
        backfill = Backfill(enabled = true, maxInitialMessages = 10000, maxCatchupMessages = 10000),
        encryption =
            Encryption(
                allow = true,
                default = true,
                appservice = true,
                msc4190 = true,
                pickleKey = templateVar(MautrixWhatsappSecret.PICKLE_KEY),
            ),
        network =
            Network(HistorySync(requestFullSync = true, fullSyncConfig = FullSyncConfig(3650))),
        logging = Logging(listOf(LogWriter(type = "stdout", format = "pretty-colored"))),
    )

private const val MAS_SECRET_DIR = "/mas"
private const val REGISTRATION_FILE = "/appservice/registration.yaml"

private fun homeserverConfig(
    database: DatabaseLogin,
    masUrl: String,
    secretsDir: String,
) =
    HomeserverConfig(
        serverName = host.name,
        publicBaseurl = host.url,
        signingKeyPath = "/keys/${SynapseSigningKey.SIGNING_KEY.key}",
        mediaStorePath = "/media",
        listeners =
            listOf(
                Listener(
                    port = 8008,
                    type = "http",
                    xForwarded = true,
                    bindAddresses = listOf("0.0.0.0"),
                    resources = listOf(ListenerResources(listOf("client"))),
                ),
                Listener(port = 9090, type = "metrics"),
            ),
        database =
            Database(
                name = "psycopg2",
                txnLimit = 10000,
                args =
                    DatabaseArgs(
                        user = database.username,
                        host = database.host,
                        database = database.name,
                    ),
            ),
        macaroonSecretKeyPath = "$secretsDir/${SynapseSecret.MACAROON_SECRET_KEY.key}",
        reportStats = false,
        suppressKeyServerWarning = true,
        enableMetrics = true,
        appServiceConfigFiles = listOf(REGISTRATION_FILE),
        experimentalFeatures =
            ExperimentalFeatures(
                msc3202TransactionExtensions = true,
                msc2409ToDeviceMessagesEnabled = true,
            ),
        // Relaxed, as recommended with a bridge: joining hundreds of bridged portal rooms
        // would hit the per-user join, invite and message throttles.
        rcJoins = JoinLimits(local = unthrottled, remote = unthrottled),
        rcInvites = InviteLimits(perRoom = unthrottled, perUser = unthrottled),
        rcMessage = unthrottled,
        passwordConfig = PasswordConfig(enabled = false),
        matrixAuthenticationService =
            MasIntegration(
                enabled = true,
                endpoint = masUrl,
                secretPath = "$MAS_SECRET_DIR/${MasSynapseSecret.MAS_SHARED_SECRET.key}",
            ),
    )

private val unthrottled = RateLimit(perSecond = 1000, burstCount = 1000)

private fun registration(bridgeUrl: String) =
    Registration(
        id = "whatsapp",
        url = bridgeUrl,
        asToken = templateVar(WhatsappAppserviceToken.AS_TOKEN),
        hsToken = templateVar(WhatsappAppserviceToken.HS_TOKEN),
        senderLocalpart = "whatsappbot",
        rateLimited = false,
        pushEphemeral = true,
        msc3202 = true,
        namespaces =
            RegistrationNamespaces(
                listOf(
                    UserNamespace(
                        regex = "^@whatsapp_.*:${host.name.replace(".", "\\.")}$",
                        exclusive = true,
                    ),
                    UserNamespace(
                        regex = "^@whatsappbot:${host.name.replace(".", "\\.")}$",
                        exclusive = true,
                    ),
                )
            ),
    )
