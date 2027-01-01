package namespaces.auth.authelia

interface UsesSso {
  val oidcClients: List<OidcClient>
}
