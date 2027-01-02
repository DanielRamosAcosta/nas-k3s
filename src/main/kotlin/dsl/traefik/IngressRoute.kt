package dsl.traefik

import dsl.AppScope
import dsl.K8sDsl
import dsl.networking.ServiceRef

@K8sDsl
class IngressRouteScope
internal constructor(
    private val host: String,
    private val service: ServiceRef,
    private val guards: List<MiddlewareRef>,
    private val rejecting: List<String>,
    private val backend: (ServiceRef) -> String,
) {
  internal val services = mutableSetOf(service)
  internal val routes = mutableListOf<Map<String, Any>>()

  fun PathPrefix(prefix: String, middlewares: List<MiddlewareRef> = emptyList()) {
    routes += route("Host(`$host`) && PathPrefix(`$prefix`)", middlewares)
  }

  fun PathRegexp(regex: String, to: ServiceRef) {
    services += to
    routes += route("Host(`$host`) && PathRegexp(`$regex`)", emptyList(), to)
  }

  internal fun route(
      match: String,
      middlewares: List<MiddlewareRef>,
      service: ServiceRef = this.service,
  ): Map<String, Any> = buildMap {
    put("match", match + rejecting.joinToString("") { " && !ClientIP(`$it`)" })
    put("kind", "Rule")
    put("services", listOf(mapOf("name" to backend(service), "port" to service.port)))
    val chain = guards + middlewares
    if (chain.isNotEmpty()) put("middlewares", chain.map { mapOf("name" to it.name) })
  }
}

private const val TLS_ENTRY_POINT = "websecure"
private const val TLS_STORE = "default"

context(scope: AppScope)
fun IngressRoute(
    service: ServiceRef,
    at: String,
    middlewares: List<MiddlewareRef> = emptyList(),
    guards: List<MiddlewareRef> = emptyList(),
    rejecting: List<String> = emptyList(),
    tlsOption: TlsOptionRef? = null,
    annotations: Map<String, String> = emptyMap(),
    paths: PublishedPaths = PublishedPaths.All,
    extraRoutes: IngressRouteScope.() -> Unit = {},
) {
  val routes = IngressRouteScope(at, service, guards, rejecting) { backendOf(it) }
  val hostRoutes = paths.conditions.map { routes.route("Host(`$at`)$it", middlewares) }
  routes.extraRoutes()
  scope.routed += routes.services

  TraefikResource(
      "IngressRoute",
      "${service.name}-ingressroute",
      mapOf(
          "entryPoints" to listOf(TLS_ENTRY_POINT),
          "routes" to hostRoutes + routes.routes,
          "tls" to
              buildMap {
                put("store", mapOf("name" to TLS_STORE))
                tlsOption?.let {
                  put("options", mapOf("name" to it.name, "namespace" to it.namespace))
                }
              },
      ),
      annotations,
  )
}
