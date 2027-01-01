package dsl.traefik

import dsl.AppScope
import dsl.CustomResource
import dsl.config.SecretRef

enum class ClientAuth(internal val type: String) {
  VERIFY_IF_GIVEN("VerifyClientCertIfGiven"),
  REQUIRE("RequireAndVerifyClientCert"),
}

class TlsOptionRef internal constructor(val name: String, val namespace: String)

context(scope: AppScope)
fun TlsOption(purpose: String): TlsOptionRef = tlsOption("${scope.name}-$purpose", emptyMap())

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
