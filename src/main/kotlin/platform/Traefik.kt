package platform

import dsl.AppScope
import dsl.networking.ServiceRef
import dsl.traefik.IngressRoute
import dsl.traefik.IngressRouteScope
import dsl.traefik.MiddlewareRef
import dsl.traefik.Plugin

/** The community plugins Traefik loads, which the middlewares refer to by [key]. */
enum class TraefikPlugin(val moduleName: String, val version: String) {
  /** Synchronous country-based filtering. */
  GEOBLOCK("github.com/PascalMinder/geoblock", "v0.3.9"),
  /** Asks CrowdSec's LAPI and blocks the IPs with an active decision. */
  BOUNCER("github.com/maxlerebourg/crowdsec-bouncer-traefik-plugin", "v1.8.5");

  val key = name.lowercase()
}

/** Publishes [service] at [at], a host of the NAS domain, whose DNS record external-dns creates. */
context(_: AppScope)
fun IngressRoute(
    service: ServiceRef,
    at: PublicHost,
    middlewares: List<MiddlewareRef> = emptyList(),
    extraRoutes: IngressRouteScope.() -> Unit = {},
) = IngressRoute(service, at.name, middlewares, at.dnsAnnotations(), extraRoutes)

/**
 * What external-dns reads: where the record points, and whether to override its proxied default.
 */
private fun PublicHost.dnsAnnotations() = buildMap {
  put("external-dns.kubernetes.io/target", NAS_HOST.name)
  if (!proxied) put("external-dns.kubernetes.io/cloudflare-proxied", "false")
}

/**
 * Only lets through requests from [countries]. Calls an external geo API per new IP, cached in
 * memory. LAN clients reaching Traefik through the local DNS alias are allowed.
 */
fun GeoBlock(vararg countries: String) =
    Plugin(
        "geoblock-${countries.joinToString("-") { it.lowercase() }}",
        TraefikPlugin.GEOBLOCK.key,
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
    )
