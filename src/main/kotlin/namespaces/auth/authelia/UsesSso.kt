package namespaces.auth.authelia

/** An app that logs in through Authelia, which gathers the clients of every such app. */
interface UsesSso {
  val oidcClients: List<OidcClient>
}
