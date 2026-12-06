package dsl.traefik

import dsl.AppScope
import kotlin.time.Duration
import org.cdk8s.ApiObject
import org.cdk8s.ApiObjectMetadata
import org.cdk8s.ApiObjectProps
import org.cdk8s.JsonPatch

class MiddlewareRef internal constructor(val name: String)

/** Traefik Middleware `<app>-<purpose>` with a raw [spec]. */
context(scope: AppScope)
fun Middleware(purpose: String, spec: Map<String, Any>): MiddlewareRef {
  val name = "${scope.name}-$purpose"
  ApiObject(
          scope.chart,
          "middleware-$name",
          ApiObjectProps.builder()
              .apiVersion("traefik.io/v1alpha1")
              .kind("Middleware")
              .metadata(ApiObjectMetadata.builder().name(name).build())
              .build(),
      )
      .addJsonPatch(JsonPatch.add("/spec", spec))
  return MiddlewareRef(name)
}

/** `<app>-<purpose>-ratelimit`: [average] requests per [period], allowing bursts of [burst]. */
context(_: AppScope)
fun RateLimit(purpose: String, average: Int, burst: Int, period: Duration) =
    Middleware(
        "$purpose-ratelimit",
        mapOf(
            "rateLimit" to
                mapOf(
                    "average" to average,
                    "burst" to burst,
                    "period" to "${period.inWholeSeconds}s",
                )
        ),
    )

/** A middleware provided by the Traefik plugin [plugin], configured with [config]. */
context(_: AppScope)
fun Plugin(purpose: String, plugin: String, config: Map<String, Any>) =
    Middleware(purpose, mapOf("plugin" to mapOf(plugin to config)))
