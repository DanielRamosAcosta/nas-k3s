package platform

import dsl.AppScope
import dsl.networking.ServiceRef
import dsl.traefik.IngressRoute
import dsl.traefik.IngressRouteScope
import dsl.traefik.IpAllowList
import dsl.traefik.Middleware
import dsl.traefik.MiddlewareRef
import dsl.traefik.Plugin
import dsl.traefik.PublishedPaths
import dsl.traefik.TlsOption

enum class TraefikPlugin(val moduleName: String, val version: String) {
  GEOBLOCK("github.com/PascalMinder/geoblock", "v0.3.9"),
  BOUNCER("github.com/maxlerebourg/crowdsec-bouncer-traefik-plugin", "v1.8.5");

  val key = name.lowercase()
}

/**
 * Only Cloudflare has the client certificate that Traefik's default TLS options check, so the hosts
 * it does not proxy opt out of it. Those reject Cloudflare instead: Traefik would believe the
 * client IP that anyone's Worker claims.
 */
context(scope: AppScope)
fun IngressRoute(
    service: ServiceRef,
    at: PublicHost,
    middlewares: List<MiddlewareRef> = emptyList(),
    paths: PublishedPaths = PublishedPaths.All,
    extraRoutes: IngressRouteScope.() -> Unit = {},
) {
  val guards = if (at.proxied) listOf(scope.cloudflareOnly()) else emptyList()
  val rejecting = if (at.proxied) emptyList() else CLOUDFLARE_EDGES
  val tlsOption = if (at.proxied) null else TlsOption("no-client-cert")
  IngressRoute(
      service,
      at.name,
      middlewares,
      guards,
      rejecting,
      tlsOption,
      at.dnsAnnotations(),
      paths,
      extraRoutes,
  )
}

private fun AppScope.cloudflareOnly() =
    once("cloudflare-only") { Middleware(IpAllowList("cloudflare-only", CLOUDFLARE_EDGES)) }

private fun PublicHost.dnsAnnotations() = buildMap {
  put("external-dns.kubernetes.io/target", NAS_HOST.name)
  if (!proxied) put("external-dns.kubernetes.io/cloudflare-proxied", "false")
}

private const val GEOBLOCK_TIMEOUT_MS = 500
private const val GEOBLOCK_CACHED_IPS = 1024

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
            "apiTimeoutMs" to GEOBLOCK_TIMEOUT_MS,
            "cacheSize" to GEOBLOCK_CACHED_IPS,
            "forceMonthlyUpdate" to true,
            "allowUnknownCountries" to false,
            "unknownCountryApiResponse" to "nil",
            "countries" to countries.toList(),
        ),
    )
