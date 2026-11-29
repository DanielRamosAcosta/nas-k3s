package dsl.networking

import dsl.AppScope
import org.cdk8s.ApiObject
import org.cdk8s.ApiObjectMetadata
import org.cdk8s.ApiObjectProps
import org.cdk8s.JsonPatch

context(scope: AppScope)
fun IngressRoute(service: ServiceRef, host: String) {
  val route =
      mapOf(
          "match" to "Host(`$host`)",
          "kind" to "Rule",
          "services" to listOf(mapOf("name" to service.name, "port" to service.port)),
      )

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
                  "routes" to listOf(route),
                  "tls" to mapOf("store" to mapOf("name" to "default")),
              ),
          )
      )
}
