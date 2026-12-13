package namespaces.auth.authelia

/**
 * An app that logs in through Authelia. Each app declares its own, since it knows its host and its
 * callback paths. Reference:
 * https://www.authelia.com/configuration/identity-providers/openid-connect/clients/
 */
class OidcClient(
    val clientId: String,
    /** Name shown on the consent screen. */
    val clientName: String,
    /** Hashed secret of a confidential client; a public client has none. */
    val clientSecret: String? = null,
    /** A client that cannot keep a secret, like a single-page app or a CLI. */
    val public: Boolean? = null,
    /** Claims put in the ID token, rather than only served by the userinfo endpoint. */
    val claimsPolicy: ClaimsPolicy? = null,
    /** `implicit` skips the consent screen. */
    val consentMode: String,
    val requirePkce: Boolean? = null,
    /** Enforces PKCE with this method (`plain` or `S256`), which also implies [requirePkce]. */
    val pkceChallengeMethod: String? = null,
    /** Exact URIs the client may redirect to after the login. */
    val redirectUris: List<String>,
    /** Scopes Authelia defines that the client may request. */
    val scopes: List<String>,
    /** Scopes of this app only, which the client may request too. */
    val customScopes: List<CustomScope> = emptyList(),
    /** Default: `authorization_code`. */
    val grantTypes: List<String>? = null,
    /** Default: `client_secret_basic` for a confidential client, `none` for a public one. */
    val tokenEndpointAuthMethod: String? = null,
    /** Signs access tokens as JWTs with this algorithm, instead of issuing opaque ones. */
    val accessTokenSignedResponseAlg: String? = null,
    /** Signs the userinfo response with this algorithm, instead of returning plain JSON. */
    val userinfoSignedResponseAlg: String? = null,
) {
  /** Every scope the client may request: Authelia's and its own. */
  val grantedScopes = scopes + customScopes.map { it.name }
}

/** Claims an app gets in its ID token. Several clients of the same app may share one. */
data class ClaimsPolicy(
    val name: String,
    val idToken: List<String>,
    val customClaims: List<CustomClaim> = emptyList(),
)

/** A claim Authelia does not define, filled from a user [attribute]. */
data class CustomClaim(val name: String, val attribute: UserAttribute)

/** A user attribute: one of Authelia's (like `username`), or computed from an [expression]. */
data class UserAttribute(
    val name: String,
    /** A Common Expression Language expression over the user's other attributes. */
    val expression: String? = null,
)

/** A scope Authelia does not define, granting [claims]. */
data class CustomScope(val name: String, val claims: List<CustomClaim>)

/**
 * The client id sealed in Authelia's secret as
 * `IDENTITY_PROVIDERS_OIDC_CLIENTS_<CLIENT>_CLIENT_ID`.
 */
fun sealedClientId(client: String) =
    autheliaEnv("IDENTITY_PROVIDERS_OIDC_CLIENTS_${client}_CLIENT_ID")

/**
 * The client secret digest sealed in Authelia's secret as
 * `IDENTITY_PROVIDERS_OIDC_CLIENTS_<CLIENT>_CLIENT_SECRET_DIGEST`.
 */
fun sealedClientSecret(client: String) =
    autheliaEnv("IDENTITY_PROVIDERS_OIDC_CLIENTS_${client}_CLIENT_SECRET_DIGEST")

/** Expanded by Authelia's `template` filter when it loads the file, so values stay out of git. */
private fun autheliaEnv(variable: String) = "{{ env `$variable` }}"
