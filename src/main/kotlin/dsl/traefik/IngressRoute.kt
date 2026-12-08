package dsl.traefik

import dsl.AppScope
import dsl.K8sDsl
import dsl.networking.ServiceRef
import org.cdk8s.ApiObject
import org.cdk8s.ApiObjectMetadata
import org.cdk8s.ApiObjectProps
import org.cdk8s.JsonPatch

@K8sDsl
class IngressRouteScope
internal constructor(private val host: String, private val service: ServiceRef) {
  internal val routes = mutableListOf<Map<String, Any>>()

  fun PathPrefix(prefix: String, middlewares: List<MiddlewareRef> = emptyList()) {
    routes += route("Host(`$host`) && PathPrefix(`$prefix`)", middlewares)
  }

  internal fun route(match: String, middlewares: List<MiddlewareRef>): Map<String, Any> = buildMap {
    put("match", match)
    put("kind", "Rule")
    put("services", listOf(mapOf("name" to service.name, "port" to service.port)))
    if (middlewares.isNotEmpty()) put("middlewares", middlewares.map { mapOf("name" to it.name) })
  }
}

object IngressRoute {
  /**
   * A Traefik IngressRoute `<service>-ingressroute` publishing [service] at the host [at] over TLS,
   * plus any [extraRoutes] (more specific matches on the same host). Returns [service], so exposing
   * and publishing a workload is a single expression.
   */
  context(scope: AppScope)
  fun publishing(
      service: ServiceRef,
      at: String,
      middlewares: List<MiddlewareRef> = emptyList(),
      entryPoint: String = "websecure",
      tlsStore: String = "default",
      extraRoutes: IngressRouteScope.() -> Unit = {},
  ): ServiceRef = publish(service, at, middlewares, entryPoint, tlsStore, extraRoutes)
}

context(scope: AppScope)
private fun publish(
    service: ServiceRef,
    host: String,
    middlewares: List<MiddlewareRef>,
    entryPoint: String,
    tlsStore: String,
    extraRoutes: IngressRouteScope.() -> Unit,
): ServiceRef {
  val routes = IngressRouteScope(host, service)
  val hostRoute = routes.route("Host(`$host`)", middlewares)
  routes.extraRoutes()

  ApiObject(
          scope.chart,
          "ingressroute-${service.name}",
          ApiObjectProps.builder()
              .apiVersion("traefik.io/v1alpha1")
              .kind("IngressRoute")
              .metadata(ApiObjectMetadata.builder().name("${service.name}-ingressroute").build())
              .build(),
      )
      .addJsonPatch(
          JsonPatch.add(
              "/spec",
              mapOf(
                  "entryPoints" to listOf(entryPoint),
                  "routes" to listOf(hostRoute) + routes.routes,
                  "tls" to mapOf("store" to mapOf("name" to tlsStore)),
              ),
          )
      )
  return service
}
