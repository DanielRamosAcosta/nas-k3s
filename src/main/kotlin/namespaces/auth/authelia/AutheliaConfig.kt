package namespaces.auth.authelia

import dsl.config.Verbatim
import namespaces.databases.DatabaseLogin
import namespaces.system.smtprelay.Mailer
import platform.DOMAIN
import platform.PublicHost

internal fun autheliaConfig(
    host: PublicHost,
    database: DatabaseLogin,
    mail: Mailer,
    usersFile: String,
    jwksKeyFile: String,
    clients: List<OidcClient>,
): AutheliaConfig {
  val allClients = clients + clientsOfAppsNotPortedYet
  return AutheliaConfig(
      telemetry = Telemetry(Metrics(enabled = true)),
      log = Log(format = "json"),
      authenticationBackend =
          AuthenticationBackend(
              passwordReset = PasswordReset(disable = true),
              file = FileBackend(path = usersFile),
          ),
      storage =
          Storage(
              Postgres(
                  address = "tcp://${database.host}",
                  username = database.username,
                  database = database.name,
              )
          ),
      accessControl = AccessControl(defaultPolicy = "two_factor"),
      webauthn = Webauthn(enablePasskeyLogin = true, experimentalEnablePasskeyUvTwoFactors = true),
      session =
          Session(
              listOf(
                  SessionCookie(
                      domain = DOMAIN,
                      autheliaUrl = host.url,
                  )
              )
          ),
      notifier =
          Notifier(
              Smtp(
                  address = "smtp://${mail.host}:${mail.port}",
                  sender = mail.sender,
                  subject = "[NAS] {title}",
                  disableRequireTls = true,
                  tls = Tls(skipVerify = true),
              )
          ),
      definitions = Definitions(userAttributes(allClients)),
      identityProviders =
          IdentityProviders(
              Oidc(
                  cors =
                      Cors(
                          endpoints =
                              listOf(
                                  "authorization",
                                  "pushed-authorization-request",
                                  "token",
                                  "revocation",
                                  "introspection",
                                  "userinfo",
                              ),
                          allowedOriginsFromClientRedirectUris = true,
                      ),
                  jwks =
                      listOf(
                          Jwk(
                              keyId = "main",
                              key =
                                  Verbatim(
                                      """{{ secret "$jwksKeyFile" | mindent 10 "|" | msquote }}"""
                                  ),
                          )
                      ),
                  claimsPolicies = claimsPolicies(allClients),
                  scopes = customScopes(allClients),
                  clients = allClients.map { it.toDefinition() },
              )
          ),
  )
}

private val argocdPolicy = ClaimsPolicy("argocd", idToken = listOf("email", "groups"))

// Each one moves to its app once the app is ported.
private val clientsOfAppsNotPortedYet =
    listOf(
        OidcClient(
            clientId = sealed(OidcClientCredential.GRAFANA_CLIENT_ID),
            clientName = "Grafana",
            clientSecret = sealed(OidcClientCredential.GRAFANA_CLIENT_SECRET_DIGEST),
            claimsPolicy =
                ClaimsPolicy(
                    "grafana",
                    idToken = listOf("email", "name", "groups", "preferred_username"),
                ),
            consentMode = "implicit",
            requirePkce = true,
            pkceChallengeMethod = "S256",
            redirectUris = PublicHost("grafana").urls("/login/generic_oauth"),
            scopes = listOf("openid", "profile", "email", "groups"),
        ),
        OidcClient(
            clientId = sealed(OidcClientCredential.ARGOCD_CLIENT_ID),
            clientName = "ArgoCD",
            clientSecret = sealed(OidcClientCredential.ARGOCD_CLIENT_SECRET_DIGEST),
            claimsPolicy = argocdPolicy,
            consentMode = "implicit",
            redirectUris = PublicHost("argocd").urls("/auth/callback"),
            scopes = listOf("openid", "email", "groups", "offline_access"),
            grantTypes = listOf("authorization_code", "refresh_token"),
        ),
        OidcClient(
            clientId = sealed(OidcClientCredential.FACTURASCRIPTS_CLIENT_ID),
            clientName = "FacturaScripts",
            clientSecret = sealed(OidcClientCredential.FACTURASCRIPTS_CLIENT_SECRET_DIGEST),
            consentMode = "implicit",
            requirePkce = true,
            pkceChallengeMethod = "S256",
            redirectUris = PublicHost("facturas").urls("/oidc/callback"),
            scopes = listOf("openid", "profile", "email"),
            userinfoSignedResponseAlg = "RS256",
        ),
        OidcClient(
            clientId = "synapse",
            clientName = "Synapse",
            clientSecret = sealed(OidcClientCredential.SYNAPSE_CLIENT_SECRET_DIGEST),
            consentMode = "implicit",
            redirectUris = PublicHost("matrix").urls("/_synapse/client/oidc/callback"),
            scopes = listOf("openid", "profile", "email"),
        ),
        OidcClient(
            clientId = sealed(OidcClientCredential.ARGOCD_CLI_CLIENT_ID),
            clientName = "ArgoCD CLI",
            public = true,
            claimsPolicy = argocdPolicy,
            consentMode = "implicit",
            pkceChallengeMethod = "S256",
            redirectUris = listOf("http://localhost:8085/auth/callback"),
            scopes = listOf("openid", "offline_access", "email", "groups"),
            grantTypes = listOf("authorization_code", "refresh_token"),
        ),
        OidcClient(
            clientId = "wger",
            clientName = "wger",
            clientSecret = sealed(OidcClientCredential.WGER_CLIENT_SECRET_DIGEST),
            consentMode = "implicit",
            redirectUris = PublicHost("gym").urls("/account/oidc/authelia/login/callback/"),
            scopes = listOf("openid", "profile", "email"),
            tokenEndpointAuthMethod = "client_secret_post",
        ),
    )

private fun claimsPolicies(clients: List<OidcClient>) =
    clients
        .mapNotNull { it.claimsPolicy }
        .uniqueByName { it.name }
        .mapValues { (_, policy) ->
          ClaimsPolicyDefinition(
              idToken = policy.idToken,
              customClaims =
                  policy.customClaims
                      .associate { it.name to CustomClaimDefinition(it.attribute.name) }
                      .ifEmpty { null },
          )
        }

private fun customScopes(clients: List<OidcClient>) =
    clients
        .flatMap { it.customScopes }
        .uniqueByName { it.name }
        .mapValues { (_, scope) -> ScopeDefinition(scope.claims.map { it.name }) }

/** The attributes the custom claims are filled from, except Authelia's own. */
private fun userAttributes(clients: List<OidcClient>) =
    clients
        .flatMap { client ->
          client.claimsPolicy?.customClaims.orEmpty() + client.customScopes.flatMap { it.claims }
        }
        .map { it.attribute }
        .filter { it.expression != null }
        .uniqueByName { it.name }
        .mapValues { (_, attribute) -> UserAttributeDefinition(attribute.expression!!) }

/** Several clients may bring the same definition, but never two different ones with one name. */
private fun <T> List<T>.uniqueByName(name: (T) -> String): Map<String, T> =
    distinct().groupBy(name).mapValues { (key, definitions) ->
      checkNotNull(definitions.singleOrNull()) { "Two different OIDC definitions named '$key'" }
    }

private fun OidcClient.toDefinition() =
    ClientDefinition(
        clientId = clientId,
        clientName = clientName,
        clientSecret = clientSecret,
        public = public,
        claimsPolicy = claimsPolicy?.name,
        consentMode = consentMode,
        requirePkce = requirePkce,
        pkceChallengeMethod = pkceChallengeMethod,
        redirectUris = redirectUris,
        scopes = grantedScopes,
        grantTypes = grantTypes,
        // `code` is the default, but Authelia checks offline_access before applying it and warns on
        // every start (a future error) unless response_types is explicit.
        responseTypes = if ("offline_access" in grantedScopes) listOf("code") else null,
        tokenEndpointAuthMethod = tokenEndpointAuthMethod,
        userinfoSignedResponseAlg = userinfoSignedResponseAlg,
    )
