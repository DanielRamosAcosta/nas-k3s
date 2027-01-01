package dsl.traefik

import dsl.AppScope
import dsl.CustomResource
import dsl.config.SecretRef
import kotlin.time.Duration

class MiddlewareRef internal constructor(val name: String)

class MiddlewareSpec(val purpose: String, val spec: Map<String, Any>)

context(scope: AppScope)
fun Middleware(spec: MiddlewareSpec, purpose: String = spec.purpose): MiddlewareRef {
  val name = "${scope.name}-$purpose"
  CustomResource("traefik.io/v1alpha1", "Middleware", name, spec.spec)
  return MiddlewareRef(name)
}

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

fun IpAllowList(purpose: String, ranges: List<String>) =
    MiddlewareSpec(purpose, mapOf("ipAllowList" to mapOf("sourceRange" to ranges)))

/** [users] holds a single key, in htpasswd format. The app behind never sees the credentials. */
fun BasicAuth(users: SecretRef) =
    MiddlewareSpec(
        "basic-auth",
        mapOf("basicAuth" to mapOf("secret" to users.name, "removeHeader" to true)),
    )

fun Plugin(purpose: String, plugin: String, config: Map<String, Any>) =
    MiddlewareSpec(purpose, mapOf("plugin" to mapOf(plugin to config)))
