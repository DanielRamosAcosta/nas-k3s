package dsl.traefik

import dsl.AppScope
import dsl.CustomResource
import dsl.K8sDsl
import dsl.networking.ServiceRef

@K8sDsl
class IngressRouteScope
internal constructor(
    private val host: String,
    private val service: ServiceRef,
    private val guards: List<MiddlewareRef>,
) {
  internal val routes = mutableListOf<Map<String, Any>>()

  fun PathPrefix(prefix: String, middlewares: List<MiddlewareRef> = emptyList()) {
    routes += route("Host(`$host`) && PathPrefix(`$prefix`)", middlewares)
  }

  /** Sends the paths matching [regex] to another service, [to]. */
  fun PathRegexp(regex: String, to: ServiceRef) {
    routes += route("Host(`$host`) && PathRegexp(`$regex`)", emptyList(), to)
  }

  internal fun route(
      match: String,
      middlewares: List<MiddlewareRef>,
      service: ServiceRef = this.service,
  ): Map<String, Any> = buildMap {
    put("match", match)
    put("kind", "Rule")
    put("services", listOf(mapOf("name" to service.name, "port" to service.port)))
    val chain = guards + middlewares
    if (chain.isNotEmpty()) put("middlewares", chain.map { mapOf("name" to it.name) })
  }
}

/** Traefik's TLS entry point; the plain one only redirects here. */
private const val TLS_ENTRY_POINT = "websecure"
/** The TLS store Traefik fills with the wildcard certificate of the public domain. */
private const val TLS_STORE = "default"

/**
 * Traefik IngressRoute `<service>-ingressroute` publishing [service] at the host [at] over TLS,
 * plus any [extraRoutes] (more specific matches on the same host). The [guards] run first on every
 * route, the extra ones included; the [middlewares], only on the host's. Without [tlsOption], the
 * host takes the cluster-wide default one.
 */
context(scope: AppScope)
fun IngressRoute(
    service: ServiceRef,
    at: String,
    middlewares: List<MiddlewareRef> = emptyList(),
    guards: List<MiddlewareRef> = emptyList(),
    tlsOption: TlsOptionRef? = null,
    annotations: Map<String, String> = emptyMap(),
    extraRoutes: IngressRouteScope.() -> Unit = {},
) {
  val routes = IngressRouteScope(at, service, guards)
  val hostRoute = routes.route("Host(`$at`)", middlewares)
  routes.extraRoutes()

  CustomResource(
      "traefik.io/v1alpha1",
      "IngressRoute",
      "${service.name}-ingressroute",
      mapOf(
          "entryPoints" to listOf(TLS_ENTRY_POINT),
          "routes" to listOf(hostRoute) + routes.routes,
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
