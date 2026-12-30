package dsl.traefik

import dsl.AppScope
import dsl.CustomResource
import kotlin.time.Duration

class MiddlewareRef internal constructor(val name: String)

/** What a Traefik Middleware does, before any app emits it as `<app>-<purpose>`. */
class MiddlewareSpec(val purpose: String, val spec: Map<String, Any>)

/** Emits [spec] as the Traefik Middleware `<app>-<purpose>`. */
context(scope: AppScope)
fun Middleware(spec: MiddlewareSpec, purpose: String = spec.purpose): MiddlewareRef {
  val name = "${scope.name}-$purpose"
  CustomResource("traefik.io/v1alpha1", "Middleware", name, spec.spec)
  return MiddlewareRef(name)
}

/** [average] requests per [period], allowing bursts of [burst]. */
fun RateLimit(average: Int, burst: Int, period: Duration) =
    MiddlewareSpec(
        "ratelimit",
        mapOf(
            "rateLimit" to
                mapOf(
                    "average" to average,
                    "burst" to burst,
                    "period" to "${period.inWholeSeconds}s",
                )
        ),
    )

/** Only lets through the connections from [ranges], whatever X-Forwarded-For says. */
fun IpAllowList(purpose: String, ranges: List<String>) =
    MiddlewareSpec(purpose, mapOf("ipAllowList" to mapOf("sourceRange" to ranges)))

/** A middleware provided by the Traefik plugin [plugin], configured with [config]. */
fun Plugin(purpose: String, plugin: String, config: Map<String, Any>) =
    MiddlewareSpec(purpose, mapOf("plugin" to mapOf(plugin to config)))
