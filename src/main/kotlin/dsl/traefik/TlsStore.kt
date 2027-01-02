package dsl.traefik

import dsl.AppScope

context(_: AppScope)
fun DefaultTlsStore(resolver: String, main: String, sans: List<String>) {
  TraefikResource(
      "TLSStore",
      "default",
      mapOf(
          "defaultGeneratedCert" to
              mapOf("resolver" to resolver, "domain" to mapOf("main" to main, "sans" to sans))
      ),
  )
}
