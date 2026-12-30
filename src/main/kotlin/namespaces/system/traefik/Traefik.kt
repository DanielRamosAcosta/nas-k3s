package namespaces.system.traefik

import dsl.AppScope
import dsl.CustomResource
import dsl.config.toValues
import dsl.helm.HelmChart
import dsl.sealedsecrets.SealedSecret
import dsl.traefik.ClientAuth
import dsl.traefik.DefaultTlsOption
import namespaces.system.crowdsec.Crowdsec
import platform.CLOUDFLARE_EDGES
import platform.Cluster
import platform.DOMAIN
import platform.Namespace
import platform.NasApp
import platform.TraefikPlugin
import versions.Charts

private const val ACME_RESOLVER = "letsencrypt"
private const val ACME_DIR = "/acme"

/** The NAS's entry point: terminates TLS and routes every public host to its Service. */
object Traefik : NasApp("traefik", Namespace.SYSTEM) {
  private const val ACME_EMAIL = "danielramosacosta1@gmail.com"

  override fun AppScope.declare(cluster: Cluster) {
    val cfToken = SealedSecret(TraefikCfDnsApiToken.entries, purpose = "cf-dns-api-token")
    val bouncerKey = Crowdsec.lapi.bouncerKeyMount
    val bouncerKeyVolume =
        Volume(bouncerKey.secret.name, secret = SecretVolume(bouncerKey.secret.name))
    val bouncerKeyVolumeMount =
        VolumeMount(bouncerKey.secret.name, mountPath = bouncerKey.directory, readOnly = true)
    val values =
        TraefikValues(
            priorityClassName = "system-cluster-critical",
            tolerations =
                listOf(
                    Toleration(key = "CriticalAddonsOnly", operator = "Exists"),
                    Toleration(
                        key = "node-role.kubernetes.io/control-plane",
                        operator = "Exists",
                        effect = "NoSchedule",
                    ),
                ),
            // Issues the wildcard of the default TLSStore through a DNS-01 challenge.
            certificatesResolvers =
                mapOf(
                    ACME_RESOLVER to
                        CertificatesResolver(
                            Acme(
                                email = ACME_EMAIL,
                                storage = "$ACME_DIR/acme.json",
                                dnsChallenge = DnsChallenge(provider = "cloudflare"),
                            )
                        )
                ),
            experimental =
                Experimental(
                    TraefikPlugin.entries.associate {
                      it.key to Plugin(it.moduleName, it.version)
                    }
                ),
            env =
                listOf(
                    EnvVar(
                        "CF_DNS_API_TOKEN",
                        ValueFrom(
                            SecretKeyRef(cfToken.name, TraefikCfDnsApiToken.CF_DNS_API_TOKEN.key)
                        ),
                    )
                ),
            deployment =
                Deployment(
                    listOf(
                        Volume("acme", hostPath = HostPath("/data/traefik", "DirectoryOrCreate")),
                        bouncerKeyVolume,
                    )
                ),
            additionalVolumeMounts =
                listOf(
                    VolumeMount("acme", mountPath = ACME_DIR),
                    bouncerKeyVolumeMount,
                ),
            // The new pod cannot start until the old one frees the host ports.
            updateStrategy = UpdateStrategy(RollingUpdate(maxUnavailable = 1, maxSurge = 0)),
            // The host ports are the only way in, and they keep the client IP. A LoadBalancer adds
            // k3s's svclb, which replaces it with its own and hides it from GeoBlock and CrowdSec.
            // Trusting Cloudflare's edges as proxies gives X-Forwarded-For the real client IP of
            // the proxied hosts (logs, rate limits, CrowdSec).
            ports =
                Ports(
                    web =
                        EntryPoint(
                            hostPort = 80,
                            http = PortHttp(Redirections(RedirectionTarget("websecure", "https"))),
                            forwardedHeaders = ForwardedHeaders(CLOUDFLARE_EDGES),
                        ),
                    websecure =
                        EntryPoint(
                            hostPort = 443,
                            forwardedHeaders = ForwardedHeaders(CLOUDFLARE_EDGES),
                            // The default 60s kills any upload slower than a minute (large Immich
                            // videos).
                            transport = Transport(RespondingTimeouts(readTimeout = "3600s")),
                        ),
                ),
            // In JSON, so the per-request fields stay parseable in Loki.
            accessLog = AccessLogs(enabled = true, format = "json"),
            service =
                ChartService(ServiceSpec(type = "ClusterIP", ipFamilyPolicy = "PreferDualStack")),
        )

    HelmChart(Charts.TRAEFIK, values = values.toValues()) {}

    // The default store serves a Let's Encrypt wildcard, which both the Cloudflare-proxied hosts
    // and the ones exposed directly accept.
    DefaultTlsStore(resolver = ACME_RESOLVER, main = DOMAIN, sans = listOf("*.$DOMAIN"))

    // Cloudflare's Authenticated Origin Pulls: it presents a certificate only our zone has, which
    // tells it from the rest of Cloudflare's network. It expires on 2031-12-29, and without a valid
    // one no proxied host answers.
    DefaultTlsOption(
        ClientAuth.REQUIRE,
        ca = SealedSecret(TraefikOriginPullCa.entries, purpose = "origin-pull-ca"),
    )
  }
}

context(_: AppScope)
private fun DefaultTlsStore(resolver: String, main: String, sans: List<String>) {
  CustomResource(
      "traefik.io/v1alpha1",
      "TLSStore",
      "default",
      mapOf(
          "defaultGeneratedCert" to
              mapOf("resolver" to resolver, "domain" to mapOf("main" to main, "sans" to sans))
      ),
  )
}
