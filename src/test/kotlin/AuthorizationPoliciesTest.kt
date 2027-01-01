import namespaces.auth.authelia.AuthorizationPolicyDefinition
import namespaces.auth.authelia.AuthorizationRule
import namespaces.auth.authelia.OidcClient
import namespaces.auth.authelia.SsoApp
import namespaces.auth.authelia.authorizationPolicies
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class AuthorizationPoliciesTest {
  @Test
  fun `an app lets in only the users it was granted to, and denies everyone else`() {
    val grants =
        mapOf(
            "owner" to setOf(SsoApp.IMMICH, SsoApp.GRAFANA),
            "friend" to setOf(SsoApp.IMMICH),
            "newcomer" to emptySet(),
        )

    val policies =
        authorizationPolicies(listOf(client(SsoApp.IMMICH), client(SsoApp.GRAFANA)), grants)

    assertEquals(
        mapOf(
            "immich" to allowingOnly("owner", "friend"),
            "grafana" to allowingOnly("owner"),
        ),
        policies,
    )
  }

  @Test
  fun `an app nobody can use is rejected before Authelia fails to start`() {
    assertThrows<IllegalStateException> {
      authorizationPolicies(listOf(client(SsoApp.IMMICH)), mapOf("newcomer" to emptySet()))
    }
  }

  private fun allowingOnly(vararg users: String) =
      AuthorizationPolicyDefinition(
          defaultPolicy = "deny",
          rules = listOf(AuthorizationRule("two_factor", users.map { listOf("user:$it") })),
      )

  private fun client(app: SsoApp) =
      OidcClient(
          app = app,
          clientName = app.name,
          consentMode = "implicit",
          redirectUris = emptyList(),
          scopes = emptyList(),
      )
}
