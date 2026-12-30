package dsl.traefik

import dsl.AppScope
import dsl.CustomResource
import dsl.config.SecretRef

/** What a TLS handshake does about the client's certificate, as Traefik names it. */
enum class ClientAuth(internal val type: String) {
  /** Lets through clients without a certificate, but not those with one of another CA. */
  VERIFY_IF_GIVEN("VerifyClientCertIfGiven"),
  REQUIRE("RequireAndVerifyClientCert"),
}

class TlsOptionRef internal constructor(val name: String, val namespace: String)

/** Emits a TLSOption with Traefik's own defaults, which ask the client for no certificate. */
context(scope: AppScope)
fun TlsOption(purpose: String): TlsOptionRef = tlsOption("${scope.name}-$purpose", emptyMap())

/**
 * Emits the cluster-wide TLSOption `default`, for every host that does not choose another one:
 * clients authenticate with a certificate signed by the CA under `ca.crt` in [ca].
 */
context(_: AppScope)
fun DefaultTlsOption(auth: ClientAuth, ca: SecretRef) {
  tlsOption(
      "default",
      mapOf("clientAuth" to mapOf("clientAuthType" to auth.type, "secretNames" to listOf(ca.name))),
  )
}

context(scope: AppScope)
private fun tlsOption(name: String, spec: Map<String, Any>): TlsOptionRef {
  CustomResource("traefik.io/v1alpha1", "TLSOption", name, spec)
  return TlsOptionRef(name, scope.namespace)
}
