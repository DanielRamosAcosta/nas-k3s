package namespaces.communications.matrix

import dsl.RootScope
import dsl.config.Naming
import dsl.config.toYaml
import dsl.networking.Service
import dsl.pod.http
import dsl.pod.tcp
import dsl.sealedsecrets.SealedSecret
import dsl.traefik.IngressRoute
import dsl.workloads.Deployment
import namespaces.auth.authelia.OidcClient
import namespaces.auth.authelia.OidcClientCredential
import namespaces.auth.authelia.OidcProvider
import namespaces.auth.authelia.sealed
import namespaces.databases.DatabaseLogin
import namespaces.databases.DatabasePassword
import namespaces.databases.DatabaseServer
import namespaces.databases.PasswordSecret
import namespaces.databases.postgres.PostgresUser
import platform.App
import platform.MetricsPort
import platform.Namespace
import platform.Port
import platform.ProbesWithStartup
import platform.PublicHost
import platform.StandardProbes
import platform.Template
import platform.publishing
import platform.templateVar

private val host = PublicHost("matrix")
private const val CLIENT_ID = "synapse"
private val scopes = listOf("openid", "profile", "email")
private const val BRIDGE_PORT = 29318

val SynapseOidcClient =
    OidcClient(
        clientId = CLIENT_ID,
        clientName = "Synapse",
        clientSecret = sealed(OidcClientCredential.SYNAPSE_CLIENT_SECRET_DIGEST),
        consentMode = "implicit",
        redirectUris = host.urls("/_synapse/client/oidc/callback"),
        scopes = scopes,
    )

/** The Matrix homeserver, with a bridge to WhatsApp. */
context(_: RootScope)
fun Matrix(
    synapseImage: String,
    bridgeImage: String,
    database: DatabaseServer<PostgresUser>,
    sso: OidcProvider,
) =
    App("matrix", Namespace.COMMUNICATIONS) {
      val synapseDb = database.login(PostgresUser.SYNAPSE)
      val bridgeDb = database.login(PostgresUser.MAUTRIXWHATSAPP)
      // Owned by Synapse's side, but both sides must present the very same tokens.
      val tokens = SealedSecret(WhatsappAppserviceToken.entries, purpose = "whatsapp-appservice")
      // Synapse loads the bridge's registration and the bridge talks back to Synapse.
      val bridgeService = Service.expectedFor("mautrix-whatsapp", port = BRIDGE_PORT)
      val synapseService = Service.expectedFor("synapse", port = 8008)

      val secretFiles = SealedSecret(SynapseSecret.entries, purpose = "synapse")
      val signingKey = SealedSecret(SynapseSigningKey.entries, purpose = "signing-key")
      val synapse =
          Deployment("synapse") {
            Container(synapseImage) {
              Port(8008)
              MetricsPort(9090)
              Env {
                Value("SYNAPSE_CONFIG_PATH", "/config/homeserver.yaml")
                DatabasePassword("PGPASSWORD", synapseDb, purpose = "synapse-shared")
              }
              Mounts {
                File(
                    "homeserver.yaml",
                    "/config",
                    toYaml(
                        homeserverConfig(synapseDb, sso, secretsDir = "/secrets"),
                        Naming.SNAKE_CASE,
                    ),
                )
                Files(secretFiles, "/secrets")
                File(signingKey, "/keys")
                Template(
                    "registration.yaml",
                    at = REGISTRATION_FILE,
                    content = toYaml(registration(bridgeService.clusterUrl()), Naming.SNAKE_CASE),
                ) {
                  Secret(tokens)
                }
                HostPath("/cold-data/synapse/media", at = "/media")
              }
              ProbesWithStartup(http("/_matrix/client/versions"))
            }
          }
      IngressRoute.publishing(Service.exposing(synapse), at = host)

      val bridgeSecret = SealedSecret(MautrixWhatsappSecret.entries, purpose = "mautrix-whatsapp")
      val bridgeDbPasswordVariable = "DB_PASSWORD"
      val bridgeDbPassword =
          bridgeDb.PasswordSecret(
              key = bridgeDbPasswordVariable,
              purpose = "mautrix-whatsapp-shared",
          )
      val bridgeConfig =
          BridgeConfig(
              homeserver =
                  BridgeHomeserver(address = synapseService.clusterUrl(), domain = host.name),
              appservice =
                  BridgeAppservice(
                      address = bridgeService.clusterUrl(),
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
                      pickleKey = templateVar(MautrixWhatsappSecret.PICKLE_KEY),
                  ),
              network =
                  Network(
                      HistorySync(requestFullSync = true, fullSyncConfig = FullSyncConfig(3650))
                  ),
              logging = Logging(listOf(LogWriter(type = "stdout", format = "pretty-colored"))),
          )
      val bridge =
          Deployment("mautrix-whatsapp") {
            // The entrypoint, which this bypasses, would su-exec to the image's uid 1337.
            RunAs(user = 1337, group = 1337)
            FsGroup(1337)
            Container(bridgeImage) {
              // The image's entrypoint needs a writable /data/config.yaml and its own registration;
              // Synapse renders the registration instead. -n keeps the config (and pickle_key) as
              // is.
              Command("/usr/bin/mautrix-whatsapp", "-n")
              Port("appservice", BRIDGE_PORT)
              Mounts {
                Template(
                    "config.yaml",
                    at = "/data/config.yaml",
                    content = toYaml(bridgeConfig, Naming.SNAKE_CASE),
                ) {
                  Secret(bridgeSecret)
                  Secret(bridgeDbPassword)
                  Secret(tokens)
                }
              }
              StandardProbes(tcp())
            }
          }
      Service.exposing(bridge)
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
