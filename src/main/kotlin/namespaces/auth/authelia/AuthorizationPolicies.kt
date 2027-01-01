package namespaces.auth.authelia

internal fun authorizationPolicies(
    clients: List<OidcClient>,
    grants: Map<String, Set<SsoApp>>,
): Map<String, AuthorizationPolicyDefinition> = clients.associate { client ->
  val allowed = grants.filterValues { client.app in it }.keys
  check(allowed.isNotEmpty()) { "Nobody can use ${client.app}, and Authelia needs a rule" }
  client.authorizationPolicy to
      AuthorizationPolicyDefinition(
          defaultPolicy = "deny",
          // A flat list would mean that the user has to be all of them at once.
          rules = listOf(AuthorizationRule("two_factor", allowed.map { listOf("user:$it") })),
      )
}

internal val OidcClient.authorizationPolicy
  get() = clientId
