package dsl.networking

import dsl.AppScope
import dsl.K8sDsl
import org.cdk8s.ApiObject
import org.cdk8s.ApiObjectMetadata
import org.cdk8s.ApiObjectProps
import org.cdk8s.JsonPatch

@K8sDsl
class IngressRouteScope
internal constructor(private val host: PublicHost, private val service: ServiceRef) {
  internal val routes = mutableListOf<Map<String, Any>>()

  fun PathPrefix(prefix: String, middlewares: List<MiddlewareRef> = emptyList()) {
    routes += route("Host(`${host.name}`) && PathPrefix(`$prefix`)", middlewares)
  }

  internal fun route(match: String, middlewares: List<MiddlewareRef>): Map<String, Any> = buildMap {
    put("match", match)
    put("kind", "Rule")
    put("services", listOf(mapOf("name" to service.name, "port" to service.port)))
    if (middlewares.isNotEmpty()) put("middlewares", middlewares.map { mapOf("name" to it.name) })
  }
}

context(scope: AppScope)
fun IngressRoute(
    service: ServiceRef,
    host: PublicHost,
    middlewares: List<MiddlewareRef> = emptyList(),
    extraRoutes: IngressRouteScope.() -> Unit = {},
) {
  val routes = IngressRouteScope(host, service)
  val hostRoute = routes.route("Host(`${host.name}`)", middlewares)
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
                  "entryPoints" to listOf("websecure"),
                  "routes" to listOf(hostRoute) + routes.routes,
                  "tls" to mapOf("store" to mapOf("name" to "default")),
              ),
          )
      )
}
