package namespaces.system.crowdsec

import dsl.config.SecretRef
import dsl.networking.ServiceRef
import dsl.sealedsecrets.SealedSecretRef
import dsl.traefik.Plugin
import platform.CLOUDFLARE_EDGES
import platform.TraefikPlugin

/** A Secret another app mounts as files in [directory]. */
data class SecretFileMount(val secret: SecretRef, val directory: String)

/**
 * CrowdSec's Local API, which the bouncers ask for the decisions. Traefik's bouncer authenticates
 * with the key of [bouncerKeyMount], mounted as a file in the Traefik pod.
 */
class CrowdsecLapi internal constructor(service: ServiceRef, bouncerKey: SealedSecretRef) {
  val bouncerKeyMount = SecretFileMount(bouncerKey.secret, "/etc/crowdsec-bouncer")

  /**
   * Blocks IPs with an active CrowdSec decision. `stream` mode caches the decisions locally instead
   * of asking the LAPI on every request. The API key is a file mounted in the Traefik pod, so it
   * never lands in git.
   */
  val bouncer =
      Plugin(
          "crowdsec-bouncer",
          TraefikPlugin.BOUNCER.key,
          mapOf(
              "enabled" to true,
              "logLevel" to "INFO",
              "crowdsecMode" to "stream",
              "updateIntervalSeconds" to 60,
              "crowdsecLapiScheme" to "http",
              "crowdsecLapiHost" to service.endpoint,
              "crowdsecLapiKeyFile" to
                  "${bouncerKeyMount.directory}/${bouncerKeyMount.secret.keys.single()}",
              "forwardedHeadersTrustedIPs" to CLOUDFLARE_EDGES,
          ),
      )
}
