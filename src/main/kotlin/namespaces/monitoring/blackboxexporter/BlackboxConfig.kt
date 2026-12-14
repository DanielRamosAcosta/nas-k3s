package namespaces.monitoring.blackboxexporter

import dsl.config.SnakeCase

/**
 * The probes the exporter offers, by [key]: a scrape job picks one with `?module=`. Reference:
 * https://github.com/prometheus/blackbox_exporter/blob/master/CONFIGURATION.md
 */
enum class BlackboxModule(val key: String, internal val module: Module) {
  /**
   * Reachability, to detect the ISP's blocks (SNI-DPI, the LaLiga case): any HTTP answer counts as
   * reachable, a 404 included, and only an RST or a timeout fails. It measures the direct answer,
   * without following redirects.
   */
  HTTP_REACHABLE(
      "http_reachable",
      Module(
          prober = "http",
          http =
              HttpProbe(
                  preferredIpProtocol = "ip4",
                  ipProtocolFallback = false,
                  followRedirects = false,
                  validStatusCodes =
                      listOf(200, 201, 202, 203, 204, 301, 302, 303, 307, 308) +
                          listOf(400, 401, 403, 404, 405, 429, 500, 502, 503, 504),
              ),
      ),
  ),
  /** An A query against the target resolver, which fails if the ISP intercepts it (DoH 1.1.1.1). */
  DNS(
      "dns",
      Module(
          prober = "dns",
          dns =
              DnsProbe(
                  preferredIpProtocol = "ip4",
                  ipProtocolFallback = false,
                  queryName = "cloudflare.com",
                  queryType = "A",
              ),
      ),
  ),
}

internal data class BlackboxConfig(val modules: Map<String, Module>) : SnakeCase

internal data class Module(
    val prober: String,
    val http: HttpProbe? = null,
    val dns: DnsProbe? = null,
)

internal data class HttpProbe(
    val preferredIpProtocol: String,
    val ipProtocolFallback: Boolean,
    val followRedirects: Boolean,
    val validStatusCodes: List<Int>,
)

internal data class DnsProbe(
    val preferredIpProtocol: String,
    val ipProtocolFallback: Boolean,
    val queryName: String,
    val queryType: String,
)
