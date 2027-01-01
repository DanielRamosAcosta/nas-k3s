package namespaces.auth.authelia

import platform.PublicHost

class OidcProvider internal constructor(host: PublicHost) {
  val issuerUrl = host.url
  val discoveryUrl = "$issuerUrl/.well-known/openid-configuration"
  val authorizationUrl = "$issuerUrl/api/oidc/authorization"
  val tokenUrl = "$issuerUrl/api/oidc/token"
  val userinfoUrl = "$issuerUrl/api/oidc/userinfo"
}
