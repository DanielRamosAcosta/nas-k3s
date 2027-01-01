package namespaces.auth.authelia

class OidcClient(
    val app: SsoApp,
    val clientName: String,
    val clientSecret: String? = null,
    val public: Boolean? = null,
    val claimsPolicy: ClaimsPolicy? = null,
    val consentMode: String,
    val requirePkce: Boolean? = null,
    val pkceChallengeMethod: String? = null,
    val redirectUris: List<String>,
    val scopes: List<String>,
    val customScopes: List<CustomScope> = emptyList(),
    val grantTypes: List<String>? = null,
    val tokenEndpointAuthMethod: String? = null,
    val userinfoSignedResponseAlg: String? = null,
) {
  val clientId = app.clientId
  val grantedScopes = scopes + customScopes.map { it.name }
}

data class ClaimsPolicy(
    val name: String,
    val idToken: List<String>,
    val customClaims: List<CustomClaim> = emptyList(),
)

data class CustomClaim(val name: String, val attribute: UserAttribute)

data class UserAttribute(
    val name: String,
    val expression: String? = null,
)

data class CustomScope(val name: String, val claims: List<CustomClaim>)

fun sealed(credential: OidcClientCredential) = "{{ env `${credential.key}` }}"
