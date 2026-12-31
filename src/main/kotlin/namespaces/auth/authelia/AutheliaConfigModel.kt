package namespaces.auth.authelia

import dsl.config.SnakeCase
import dsl.config.Verbatim

/**
 * The subset of Authelia's configuration file (`configuration.yml`) we set; every other option
 * keeps Authelia's default. Reference:
 * https://www.authelia.com/configuration/prologue/introduction/
 */
internal data class AutheliaConfig(
    val server: Server,
    val telemetry: Telemetry,
    val log: Log,
    val authenticationBackend: AuthenticationBackend,
    val storage: Storage,
    val accessControl: AccessControl,
    val webauthn: Webauthn,
    val session: Session,
    val notifier: Notifier,
    val definitions: Definitions?,
    val identityProviders: IdentityProviders,
) : SnakeCase

internal data class Server(
    /** Stops it from writing, next to its binary, a file that only Docker's healthcheck reads. */
    val disableHealthcheck: Boolean
)

internal data class Telemetry(val metrics: Metrics)

/** Prometheus metrics, served on port 9959 at `/metrics`. */
internal data class Metrics(val enabled: Boolean)

internal data class Log(
    /** `text` or `json`. */
    val format: String
)

internal data class AuthenticationBackend(
    val passwordReset: PasswordReset,
    val file: FileBackend,
)

internal data class PasswordReset(
    /** Hides the "Reset password?" link from the login portal. */
    val disable: Boolean
)

/** Users and their password hashes, read from a YAML file. */
internal data class FileBackend(val path: String)

/** The password is read from the `AUTHELIA_STORAGE_POSTGRES_PASSWORD` variable. */
internal data class Storage(val postgres: Postgres)

internal data class Postgres(
    /** `tcp://host[:port]`; the port defaults to 5432. */
    val address: String,
    val username: String,
    val database: String,
)

internal data class AccessControl(
    /** Policy of a request no rule matches: `deny`, `bypass`, `one_factor` or `two_factor`. */
    val defaultPolicy: String
)

internal data class Webauthn(
    /** Adds a "Sign in with a passkey" button below the username/password form. */
    val enablePasskeyLogin: Boolean,
    /**
     * Lets a passkey with user verification (PIN, biometrics) satisfy the `two_factor` policy on
     * its own, enabling real passwordless login. Experimental: may change or be removed in a future
     * Authelia release.
     */
    val experimentalEnablePasskeyUvTwoFactors: Boolean,
)

/** The session secret is read from the `AUTHELIA_SESSION_SECRET` variable. */
internal data class Session(val cookies: List<SessionCookie>)

internal data class SessionCookie(
    /** The cookie's domain: every protected host must be under it. */
    val domain: String,
    /** The login portal, under [domain]. */
    val autheliaUrl: String,
)

internal data class Notifier(val smtp: Smtp)

internal data class Smtp(
    /** `scheme://host:port`; `smtp` upgrades to TLS through STARTTLS if the server offers it. */
    val address: String,
    val sender: String,
    /** `{title}` is replaced by the notification's subject. */
    val subject: String,
    /** Allows sending without STARTTLS. */
    val disableRequireTls: Boolean,
    val tls: Tls,
)

internal data class Tls(
    /** Accepts any server certificate. */
    val skipVerify: Boolean
)

internal data class Definitions(val userAttributes: Map<String, UserAttributeDefinition>)

/** An attribute computed for every user, usable in claims. */
internal data class UserAttributeDefinition(
    /** A Common Expression Language expression over the user's other attributes. */
    val expression: String
)

internal data class IdentityProviders(val oidc: Oidc)

internal data class Oidc(
    val cors: Cors,
    /** The keys signing the issued JWTs. */
    val jwks: List<Jwk>,
    /** Named claims policies, assigned to clients through [ClientDefinition.claimsPolicy]. */
    val claimsPolicies: Map<String, ClaimsPolicyDefinition>,
    /** Custom scopes, granting the claims they list. */
    val scopes: Map<String, ScopeDefinition>,
    val clients: List<ClientDefinition>,
)

internal data class Cors(
    /** Endpoints answering CORS requests. */
    val endpoints: List<String>,
    /** Allows as CORS origins the origins of every client's redirect URIs. */
    val allowedOriginsFromClientRedirectUris: Boolean,
)

internal data class Jwk(
    /** Identifies the key in the JWT `kid` header. */
    val keyId: String,
    /** The PEM private key; a multi-line value, so it cannot be quoted. */
    val key: Verbatim,
)

internal data class ClaimsPolicyDefinition(
    /** Claims always included in the ID token, rather than only through the userinfo endpoint. */
    val idToken: List<String>,
    /** Claims not defined by Authelia, mapped to user attributes. */
    val customClaims: Map<String, CustomClaimDefinition>?,
)

internal data class CustomClaimDefinition(val attribute: String)

internal data class ScopeDefinition(val claims: List<String>)

/** See [OidcClient] for the options. */
internal data class ClientDefinition(
    val clientId: String,
    val clientName: String,
    val clientSecret: String?,
    val public: Boolean?,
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
