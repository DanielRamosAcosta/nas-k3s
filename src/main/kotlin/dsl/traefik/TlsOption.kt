package dsl.traefik

import dsl.AppScope

enum class ClientAuth(internal val type: String) {
  VERIFY_IF_GIVEN("VerifyClientCertIfGiven"),
  REQUIRE("RequireAndVerifyClientCert"),
}

class TlsOptionRef internal constructor(val name: String, val namespace: String)

context(scope: AppScope)
fun TlsOption(purpose: String): TlsOptionRef = tlsOption("${scope.name}-$purpose", emptyMap())

context(_: AppScope)
fun DefaultTlsOption(auth: ClientAuth, ca: IngressSecretRef) {
  tlsOption(
      "default",
      mapOf("clientAuth" to mapOf("clientAuthType" to auth.type, "secretNames" to listOf(ca.name))),
  )
}

context(_: AppScope)
private fun tlsOption(name: String, spec: Map<String, Any>): TlsOptionRef {
  TraefikResource("TLSOption", name, spec)
  return TlsOptionRef(name, INGRESS_NAMESPACE)
}
