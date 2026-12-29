package namespaces.communications.matrix

import dsl.AppScope
import dsl.config.ConfigMap
import dsl.config.toYaml
import dsl.networking.Service
import dsl.pod.http
import dsl.pod.tcp
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.Deployment
import dsl.workloads.DeploymentStrategy
import namespaces.auth.authelia.Authelia
import namespaces.auth.authelia.OidcClient
import namespaces.auth.authelia.OidcClientCredential
import namespaces.auth.authelia.OidcProvider
import namespaces.auth.authelia.UsesSso
import namespaces.auth.authelia.sealed
import namespaces.databases.DatabaseLogin
import namespaces.databases.postgres.Postgres
import namespaces.databases.postgres.PostgresUser
import platform.Cluster
import platform.ColdData
import platform.IngressRoute
import platform.MetricsPort
import platform.Namespace
import platform.NasApp
import platform.Port
import platform.ProbesWithStartup
import platform.PublicHost
import platform.RenderTemplates
import platform.StandardProbes
import platform.at
import platform.templateVar
import versions.Images

private val host = PublicHost("matrix")
private const val CLIENT_ID = "synapse"
private val scopes = listOf("openid", "profile", "email")
private const val BRIDGE_PORT = 29318

/** The Matrix homeserver, with a bridge to WhatsApp. */
object Matrix : NasApp("matrix", Namespace.COMMUNICATIONS), UsesSso {
  // Synapse loads the bridge's registration and the bridge talks back to Synapse.
  private val synapse = service(8008, purpose = "synapse")
  private val bridge = service(BRIDGE_PORT, purpose = "mautrix-whatsapp")

  override val oidcClients =
      listOf(
          OidcClient(
              clientId = CLIENT_ID,
              clientName = "Synapse",
              clientSecret = sealed(OidcClientCredential.SYNAPSE_CLIENT_SECRET_DIGEST),
              consentMode = "implicit",
              redirectUris = host.urls("/_synapse/client/oidc/callback"),
              scopes = scopes,
          ),
          OidcClient(
              clientId = MAS_CLIENT_ID,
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
    val synapseDb = Postgres.login(PostgresUser.SYNAPSE)
    val bridgeDb = Postgres.login(PostgresUser.MAUTRIXWHATSAPP)
    // Owned by Synapse's side, but both sides must present the very same tokens.
    val tokens = SealedSecret(WhatsappAppserviceToken.entries, purpose = "whatsapp-appservice")

    val secretFiles = SealedSecret(SynapseSecret.entries, purpose = "synapse")
    val signingKey = SealedSecret(SynapseSigningKey.entries, purpose = "signing-key")
    val synapseDbPassword = SealedSecret(synapseDb.password(purpose = "synapse-shared"))
    val homeserver =
        ConfigMap(
            "homeserver.yaml",
            homeserverConfig(synapseDb, Authelia.provider, secretsDir = "/secrets").toYaml(),
        )
    val registration = ConfigMap("registration.yaml", registration(bridge.url).toYaml())
    val synapseDeployment =
        Deployment("synapse") {
          // Stopped while syn2mas migrates the users to MAS.
          replicas = 0
          // Two main processes must not share a database.
          strategy = DeploymentStrategy.RECREATE
          val rendered = RenderTemplates(registration) { Secret(tokens) }
          Container(Images.SYNAPSE) {
            Port(8008)
            MetricsPort(9090)
            Env {
              Value("SYNAPSE_CONFIG_PATH", "/config/homeserver.yaml")
              "PGPASSWORD" from synapseDbPassword
            }
            Mounts {
              homeserver at "/config"
              secretFiles at "/secrets"
              signingKey at "/keys"
              rendered[registration] at REGISTRATION_FILE
              ColdData("media") at "/media"
            }
            ProbesWithStartup(http("/_matrix/client/versions"))
          }
        }
    Service(synapse, exposing = synapseDeployment)
    IngressRoute(synapse, at = host)

    val masDb = Postgres.login(PostgresUser.MAS)
    MigrationToMas(
        masConfig(masDb, Authelia.provider, serverName = host.name, synapse.url, scopes),
        homeserver,
        databasePassword = SealedSecret(masDb.password(purpose = "mas-shared")),
        synapseDatabasePassword = synapseDbPassword,
    )

    val bridgeSecret = SealedSecret(MautrixWhatsappSecret.entries, purpose = "mautrix-whatsapp")
    val bridgeDbPasswordVariable = "DB_PASSWORD"
    val bridgeDbPassword = SealedSecret(bridgeDb.password(purpose = "mautrix-whatsapp-shared"))
    val bridgeConfig =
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
                    "postgres://${bridgeDb.username}:${templateVar(bridgeDbPasswordVariable)}@" +
                        "${bridgeDb.host}/${bridgeDb.name}?sslmode=disable"
                ),
            bridge = BridgeSettings(permissions = mapOf("@dani:${host.name}" to "admin")),
            backfill =
                Backfill(enabled = true, maxInitialMessages = 10000, maxCatchupMessages = 10000),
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
    val bridgeConfigTemplate = ConfigMap("config.yaml", bridgeConfig.toYaml())
    val bridgeDeployment =
        Deployment("mautrix-whatsapp") {
          // Stopped while syn2mas migrates the users to MAS.
          replicas = 0
          // Two bridges would share the same WhatsApp session.
          strategy = DeploymentStrategy.RECREATE
          // The entrypoint, which this bypasses, would su-exec to the image's uid 1337.
          RunAs(user = 1337, group = 1337)
          FsGroup(1337)
          val rendered =
              RenderTemplates(bridgeConfigTemplate) {
                Secret(bridgeSecret)
                bridgeDbPasswordVariable from bridgeDbPassword
                Secret(tokens)
              }
          Container(Images.MAUTRIX_WHATSAPP) {
            // The image's entrypoint needs a writable /data/config.yaml and its own registration;
            // Synapse renders the registration instead. -n keeps the config (and pickle_key) as
            // is.
            Command("/usr/bin/mautrix-whatsapp", "-n")
            Port("appservice", BRIDGE_PORT)
            Mounts { rendered[bridgeConfigTemplate] at "/data/config.yaml" }
            StandardProbes(tcp())
          }
        }
    Service(bridge, exposing = bridgeDeployment)
  }
}

private const val REGISTRATION_FILE = "/appservice/registration.yaml"

private fun homeserverConfig(
    database: DatabaseLogin,
    sso: OidcProvider,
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
        registrationSharedSecretPath =
            "$secretsDir/${SynapseSecret.REGISTRATION_SHARED_SECRET.key}",
        reportStats = false,
        suppressKeyServerWarning = true,
        enableMetrics = true,
        appServiceConfigFiles = listOf(REGISTRATION_FILE),
        // For mautrix's end-to-bridge encryption: to-device messages and device-list and OTK
        // updates reach the appservices through transactions, since they can no longer /sync.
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
        oidcProviders =
            listOf(
                OidcProviderConfig(
                    idpId = "authelia",
                    idpName = "Authelia",
                    issuer = sso.issuerUrl,
                    clientId = CLIENT_ID,
                    clientSecretPath = "$secretsDir/${SynapseSecret.OIDC_CLIENT_SECRET.key}",
                    scopes = scopes,
                    allowExistingUsers = true,
                    userProfileMethod = "userinfo_endpoint",
                    userMappingProvider =
                        UserMappingProvider(
                            UserMapping(
                                localpartTemplate = "{{ user.preferred_username }}",
                                displayNameTemplate = "{{ user.name }}",
                                emailTemplate = "{{ user.email }}",
                            )
                        ),
                )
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
