package namespaces.system.crowdsec

import dsl.AppScope
import dsl.networking.ServiceRef
import dsl.traefik.Plugin

/** CrowdSec's Local API, which the bouncers ask for the decisions. */
class CrowdsecLapi internal constructor(internal val service: ServiceRef)

/**
 * Blocks IPs with an active CrowdSec decision. `stream` mode caches the decisions locally instead
 * of asking the LAPI on every request. The API key is a file mounted in the Traefik pod, so it
 * never lands in git.
 */
context(_: AppScope)
fun CrowdsecLapi.Bouncer() =
    Plugin(
        "crowdsec-bouncer",
        "bouncer",
        mapOf(
            "enabled" to true,
            "logLevel" to "INFO",
            "crowdsecMode" to "stream",
            "updateIntervalSeconds" to 60,
            "crowdsecLapiScheme" to "http",
            "crowdsecLapiHost" to "${service.host}:${service.port}",
            "crowdsecLapiKeyFile" to "/etc/crowdsec-bouncer/BOUNCER_KEY",
            "forwardedHeadersTrustedIPs" to CLOUDFLARE_CIDRS,
        ),
    )

/** Cloudflare edge ranges (https://www.cloudflare.com/ips): rarely change. */
private val CLOUDFLARE_CIDRS =
    listOf(
        "173.245.48.0/20",
        "103.21.244.0/22",
        "103.22.200.0/22",
        "103.31.4.0/22",
        "141.101.64.0/18",
        "108.162.192.0/18",
        "190.93.240.0/20",
        "188.114.96.0/20",
        "197.234.240.0/22",
        "198.41.128.0/17",
        "162.158.0.0/15",
        "104.16.0.0/13",
        "104.24.0.0/14",
        "172.64.0.0/13",
        "131.0.72.0/22",
        "2400:cb00::/32",
        "2606:4700::/32",
        "2803:f800::/32",
        "2405:b500::/32",
        "2405:8100::/32",
        "2a06:98c0::/29",
        "2c0f:f248::/32",
    )
