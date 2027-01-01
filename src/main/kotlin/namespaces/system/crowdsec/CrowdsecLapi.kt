package namespaces.system.crowdsec

import dsl.config.SecretRef
import dsl.networking.Reachable
import dsl.networking.ServiceRef
import dsl.sealedsecrets.SealedSecretRef
import dsl.traefik.Plugin
import platform.CLOUDFLARE_EDGES
import platform.TraefikPlugin

data class SecretFileMount(val secret: SecretRef, val directory: String)

class CrowdsecLapi internal constructor(service: ServiceRef, bouncerKey: SealedSecretRef) :
    Reachable by service {
  val bouncerKeyMount = SecretFileMount(bouncerKey.secret, "/etc/crowdsec-bouncer")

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
