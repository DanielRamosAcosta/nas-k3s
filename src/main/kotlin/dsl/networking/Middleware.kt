package dsl.networking

import dsl.AppScope
import kotlin.time.Duration
import org.cdk8s.ApiObject
import org.cdk8s.ApiObjectMetadata
import org.cdk8s.ApiObjectProps
import org.cdk8s.JsonPatch

class MiddlewareRef internal constructor(val name: String)

context(scope: AppScope)
fun RateLimit(purpose: String, average: Int, burst: Int, period: Duration) =
    middleware(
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

/**
 * Only lets through requests from [countries]. Calls an external geo API per new IP, cached in
 * memory. LAN clients reaching Traefik through the local DNS alias are allowed.
 */
context(scope: AppScope)
fun GeoBlock(vararg countries: String) =
    middleware(
        "geoblock-${countries.joinToString("-") { it.lowercase() }}",
        plugin(
            "geoblock",
            mapOf(
                "silentStartUp" to false,
                "allowLocalRequests" to true,
                "logLocalRequests" to true,
                "logAllowedRequests" to false,
                "logApiRequests" to false,
                "api" to "https://get.geojs.io/v1/ip/country/{ip}",
                "apiTimeoutMs" to 500,
                "cacheSize" to 1024,
                "forceMonthlyUpdate" to true,
                "allowUnknownCountries" to false,
                "unknownCountryApiResponse" to "nil",
                "countries" to countries.toList(),
            ),
        ),
    )

/**
 * Blocks IPs with an active CrowdSec decision. `stream` mode caches the decisions locally instead
 * of asking the LAPI on every request. The API key is a file mounted in the Traefik pod, so it
 * never lands in git.
 */
context(scope: AppScope)
fun CrowdsecBouncer() =
    middleware(
        "crowdsec-bouncer",
        plugin(
            "bouncer",
            mapOf(
                "enabled" to true,
                "logLevel" to "INFO",
                "crowdsecMode" to "stream",
                "updateIntervalSeconds" to 60,
                "crowdsecLapiScheme" to "http",
                "crowdsecLapiHost" to "crowdsec-service.system.svc.cluster.local:8080",
                "crowdsecLapiKeyFile" to "/etc/crowdsec-bouncer/BOUNCER_KEY",
                "forwardedHeadersTrustedIPs" to CLOUDFLARE_CIDRS,
            ),
        ),
    )

private fun plugin(name: String, config: Map<String, Any>) =
    mapOf("plugin" to mapOf(name to config))

context(scope: AppScope)
private fun middleware(purpose: String, spec: Map<String, Any>): MiddlewareRef {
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
