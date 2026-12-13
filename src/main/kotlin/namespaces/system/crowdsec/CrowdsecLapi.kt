package namespaces.system.crowdsec

import dsl.AppScope
import dsl.config.SecretRef
import dsl.networking.ServiceRef
import dsl.traefik.Plugin
import platform.CLOUDFLARE_EDGES
import platform.TraefikPlugin

/**
 * CrowdSec's Local API, which the bouncers ask for the decisions. Traefik's bouncer authenticates
 * with [bouncerKey], mounted as a file in [bouncerKeyDir] of the Traefik pod.
 */
class CrowdsecLapi
internal constructor(internal val service: ServiceRef, val bouncerKey: SecretRef) {
  val bouncerKeyDir = "/etc/crowdsec-bouncer"
}

/**
 * Blocks IPs with an active CrowdSec decision. `stream` mode caches the decisions locally instead
 * of asking the LAPI on every request. The API key is a file mounted in the Traefik pod, so it
 * never lands in git.
 */
context(_: AppScope)
fun CrowdsecLapi.Bouncer() =
    Plugin(
        "crowdsec-bouncer",
        TraefikPlugin.BOUNCER.key,
        mapOf(
            "enabled" to true,
            "logLevel" to "INFO",
            "crowdsecMode" to "stream",
            "updateIntervalSeconds" to 60,
            "crowdsecLapiScheme" to "http",
            "crowdsecLapiHost" to "${service.host}:${service.port}",
            "crowdsecLapiKeyFile" to "$bouncerKeyDir/${bouncerKey.keys.single()}",
            "forwardedHeadersTrustedIPs" to CLOUDFLARE_EDGES,
        ),
    )
