package namespaces.auth.authelia

import dsl.config.SnakeCase
import dsl.config.Verbatim

internal data class AutheliaConfig(
    val server: Server,
    val telemetry: Telemetry,
    val log: Log,
    val authenticationBackend: AuthenticationBackend,
    val storage: Storage,
    val accessControl: AccessControl,
    val regulation: Regulation,
    val webauthn: Webauthn,
    val session: Session,
    val notifier: Notifier,
    val definitions: Definitions?,
    val identityProviders: IdentityProviders,
) : SnakeCase

internal data class Server(val disableHealthcheck: Boolean)

internal data class Telemetry(val metrics: Metrics)

internal data class Metrics(val enabled: Boolean)

internal data class Log(val format: String)

internal data class AuthenticationBackend(
    val passwordReset: PasswordReset,
    val file: FileBackend,
)

internal data class PasswordReset(val disable: Boolean)

internal data class FileBackend(val path: String)

internal data class Storage(val postgres: Postgres)

internal data class Postgres(
    val address: String,
    val username: String,
    val database: String,
)

internal data class AccessControl(val defaultPolicy: String)

internal data class Regulation(val modes: List<String>)

internal data class Webauthn(
    val enablePasskeyLogin: Boolean,
    val experimentalEnablePasskeyUvTwoFactors: Boolean,
)

internal data class Session(val cookies: List<SessionCookie>)

internal data class SessionCookie(
    val domain: String,
    val autheliaUrl: String,
)

internal data class Notifier(val smtp: Smtp)

internal data class Smtp(
    val address: String,
    val sender: String,
    val subject: String,
    val disableRequireTls: Boolean,
    val tls: Tls,
)

internal data class Tls(val skipVerify: Boolean)

internal data class Definitions(val userAttributes: Map<String, UserAttributeDefinition>)

internal data class UserAttributeDefinition(val expression: String)

internal data class IdentityProviders(val oidc: Oidc)

internal data class Oidc(
    val cors: Cors,
    val jwks: List<Jwk>,
    val authorizationPolicies: Map<String, AuthorizationPolicyDefinition>,
    val claimsPolicies: Map<String, ClaimsPolicyDefinition>,
    val scopes: Map<String, ScopeDefinition>,
    val clients: List<ClientDefinition>,
)

internal data class Cors(
    val endpoints: List<String>,
    val allowedOriginsFromClientRedirectUris: Boolean,
)

internal data class Jwk(
    val keyId: String,
    val key: Verbatim,
)

internal data class AuthorizationPolicyDefinition(
    val defaultPolicy: String,
    val rules: List<AuthorizationRule>,
)

internal data class AuthorizationRule(val policy: String, val subject: List<List<String>>)

internal data class ClaimsPolicyDefinition(
    val idToken: List<String>,
    val customClaims: Map<String, CustomClaimDefinition>?,
)

internal data class CustomClaimDefinition(val attribute: String)

internal data class ScopeDefinition(val claims: List<String>)

internal data class ClientDefinition(
    val clientId: String,
    val clientName: String,
    val clientSecret: String?,
    val public: Boolean?,
    val authorizationPolicy: String,
    val claimsPolicy: String?,
    val consentMode: String,
    val requirePkce: Boolean?,
    val pkceChallengeMethod: String?,
    val redirectUris: List<String>,
    val scopes: List<String>,
    val grantTypes: List<String>?,
    val responseTypes: List<String>?,
    val tokenEndpointAuthMethod: String?,
    val userinfoSignedResponseAlg: String?,
)
