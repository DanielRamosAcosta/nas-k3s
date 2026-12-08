package platform

/** An OpenID Connect provider the apps delegate their login to. */
class OidcProvider(host: PublicHost) {
  /** Base URL of the provider's discovery document (`/.well-known/openid-configuration`). */
  val issuerUrl = host.url
  val discoveryUrl = "$issuerUrl/.well-known/openid-configuration"
}
