package platform

import dsl.AppScope
import dsl.networking.ServiceRef
import dsl.traefik.IngressRoute
import dsl.traefik.IngressRouteScope
import dsl.traefik.MiddlewareRef
import dsl.traefik.Plugin

/** Publishes [service] at [at], a host of the NAS domain. */
context(_: AppScope)
fun IngressRoute.publishing(
    service: ServiceRef,
    at: PublicHost,
    middlewares: List<MiddlewareRef> = emptyList(),
    extraRoutes: IngressRouteScope.() -> Unit = {},
): ServiceRef = publishing(service, at.name, middlewares, extraRoutes = extraRoutes)

/**
 * Only lets through requests from [countries]. Calls an external geo API per new IP, cached in
 * memory. LAN clients reaching Traefik through the local DNS alias are allowed.
 */
context(_: AppScope)
fun GeoBlock(vararg countries: String) =
    Plugin(
        "geoblock-${countries.joinToString("-") { it.lowercase() }}",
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
    )
