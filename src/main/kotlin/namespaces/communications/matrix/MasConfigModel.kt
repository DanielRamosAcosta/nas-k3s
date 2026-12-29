package namespaces.communications.matrix

import dsl.config.SnakeCase

/**
 * The subset of Matrix Authentication Service's `config.yaml` we set; every other option keeps its
 * default. Reference:
 * https://element-hq.github.io/matrix-authentication-service/reference/configuration.html
 */
internal data class MasConfig(
    val http: MasHttp,
    val database: MasDatabase,
    val secrets: MasSecrets,
    val passwords: MasPasswords,
    val matrix: MasHomeserver,
    val upstreamOauth2: UpstreamOauth2,
) : SnakeCase

internal data class MasHttp(
    val publicBase: String,
    /** MAS only falls back to its default listeners when the whole `http` section is missing. */
    val listeners: List<MasListener>,
)

internal data class MasListener(
    val name: String,
    val resources: List<MasResource>,
    val binds: List<MasBind>,
)

internal data class MasResource(val name: String)

internal data class MasBind(val address: String)

internal data class MasDatabase(
    val host: String,
    val username: String,
    val passwordFile: String,
    val database: String,
)

internal data class MasSecrets(
    /** Encrypts the cookies and the secrets in the database: it can never change. */
    val encryptionFile: String,
    val keys: List<SigningKeyFile>,
)

internal data class SigningKeyFile(val keyFile: String)

internal data class MasPasswords(val enabled: Boolean, val schemes: List<PasswordScheme>)

internal data class PasswordScheme(
    val version: Int,
    val algorithm: String,
    val unicodeNormalization: Boolean,
)

internal data class MasHomeserver(
    val kind: String,
    /** Synapse's `server_name`. */
    val homeserver: String,
    val endpoint: String,
    val secretFile: String,
)

internal data class UpstreamOauth2(val providers: List<UpstreamProvider>)

internal data class UpstreamProvider(
    /** A ULID, part of the redirect URI: it can never change. */
    val id: String,
    /** The provider's id in Synapse's database, from which syn2mas links the existing users. */
    val synapseIdpId: String,
    val humanName: String,
    val issuer: String,
    val clientId: String,
    val clientSecretFile: String,
    val tokenEndpointAuthMethod: String,
    val scope: String,
    /** Authelia only serves the profile claims at its userinfo endpoint. */
    val fetchUserinfo: Boolean,
    val claimsImports: ClaimsImports,
)

/** Jinja2 templates over the OIDC userinfo. */
internal data class ClaimsImports(
    val localpart: ClaimImport,
    val displayname: ClaimImport,
    val email: ClaimImport,
)

internal data class ClaimImport(val action: String, val template: String)
