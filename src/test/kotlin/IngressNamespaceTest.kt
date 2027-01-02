import dsl.App
import dsl.RootScope
import dsl.networking.ServiceRef
import dsl.sealedsecrets.SealedKey
import dsl.sealedsecrets.SealedSecret
import dsl.traefik.BasicAuth
import dsl.traefik.ClientAuth
import dsl.traefik.DefaultTlsOption
import dsl.traefik.INGRESS_NAMESPACE
import dsl.traefik.IngressRoute
import dsl.traefik.IngressSecret
import dsl.traefik.Middleware
import dsl.traefik.RequireOnlyIngressSecrets
import io.fabric8.kubernetes.api.model.Service
import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import platform.NasPolicies

private enum class Sealed(override val ciphertext: String) : SealedKey {
  VALUE("sealed")
}

class IngressNamespaceTest {
  @Test
  fun `a route and what it needs live where Traefik looks`() {
    val web = ServiceRef("web", 80, "media")
    val objects = check {
      App("web", "media") {
        val auth = Middleware(BasicAuth(IngressSecret(Sealed.entries, "users")))
        IngressRoute(web, at = "web.example.com", middlewares = listOf(auth))
      }
    }
        .apps
        .single()
        .objects

    assertEquals(
        setOf("SealedSecret", "Middleware", "IngressRoute", "Service"),
        objects.map { it.kind }.toSet(),
    )
    assertEquals(setOf(INGRESS_NAMESPACE), objects.map { it.metadata.namespace }.toSet())
    assertEquals(
        "web.media.svc.cluster.local",
        objects.filterIsInstance<Service>().single().spec.externalName,
    )
  }

  @Test
  fun `accepts the Secrets that Traefik uses`() {
    assertDoesNotThrow {
      check {
        App("web", "media") {
          Middleware(BasicAuth(IngressSecret(Sealed.entries, "users")))
          DefaultTlsOption(ClientAuth.REQUIRE, IngressSecret(Sealed.entries, "ca"))
          SealedSecret(Sealed.entries)
        }
      }
    }
  }

  @Test
  fun `rejects a Secret that Traefik could read and does not use`() {
    assertRejected(
        "Secrets within reach of Traefik that it does not use: [web-token-sealed-secret]"
    ) {
      App("web", "media") { IngressSecret(Sealed.entries, "token") }
    }
  }

  @Test
  fun `rejects an app in the namespace of Traefik`() {
    assertRejected("Apps in the namespace of Traefik: [web]") { App("web", INGRESS_NAMESPACE) {} }
  }
}

private fun check(content: RootScope.() -> Unit) =
    RootScope(NasPolicies).apply {
      content()
      RequireOnlyIngressSecrets()
    }

private fun assertRejected(message: String, content: RootScope.() -> Unit) {
  val error = assertThrows(IllegalStateException::class.java) { check(content) }
  assertEquals(message, error.message)
}
