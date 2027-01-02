package namespaces.system.traefik

import dsl.AppScope
import dsl.CustomResource
import dsl.config.toValues
import dsl.helm.HelmChart
import dsl.networking.PodSelector
import dsl.networking.ReachableFromAnywhere
import dsl.networking.Reaches
import dsl.pod.Mi
import dsl.sealedsecrets.SealedSecret
import dsl.traefik.ClientAuth
import dsl.traefik.DefaultTlsOption
import namespaces.system.crowdsec.Crowdsec
import platform.CLOUDFLARE_EDGES
import platform.Cluster
import platform.DOMAIN
import platform.IngressController
import platform.Internet
import platform.Namespace
import platform.NasApp
import platform.TraefikPlugin
import versions.Charts

private const val ACME_RESOLVER = "letsencrypt"
private const val ACME_DIR = "/acme"

/** Of the container: the chart maps 80 and 443 of the host to them. */
private const val HTTP_PORT = 8000
private const val HTTPS_PORT = 8443
private const val DNS_PORT = 53

object Traefik : NasApp("traefik", Namespace.SYSTEM), IngressController {
  private const val ACME_EMAIL = "danielramosacosta1@gmail.com"

  override val ingressPods =
      PodSelector(
          namespace.value,
          mapOf(
              "app.kubernetes.io/name" to "traefik",
              "app.kubernetes.io/instance" to "traefik-system",
          ),
      )

  // It reads every Secret of these namespaces, so never kube-system: it holds the key that decrypts
  // the SealedSecrets.
  override val routedNamespaces =
      setOf(
          Namespace.AUTH,
          Namespace.BUSINESS,
          Namespace.COMMUNICATIONS,
          Namespace.DATABASES,
          Namespace.GAMES,
          Namespace.MEDIA,
          Namespace.MONITORING,
          Namespace.SYSTEM,
      )

  private val providers =
      Providers(
          kubernetesCRD = CrdProvider(routedNamespaces.map { it.value }),
          kubernetesIngress = IngressProvider(enabled = false),
      )

  private val onTheControlPlane =
      listOf(
          Toleration(key = "CriticalAddonsOnly", operator = "Exists"),
          Toleration(
              key = "node-role.kubernetes.io/control-plane",
              operator = "Exists",
              effect = "NoSchedule",
          ),
      )

  private val plugins =
      Experimental(TraefikPlugin.entries.associate { it.key to Plugin(it.moduleName, it.version) })

  // The new pod cannot start until the old one frees the host ports.
  private val oldPodFirst = UpdateStrategy(RollingUpdate(maxUnavailable = 1, maxSurge = 0))

  private val acmeResolver =
      mapOf(
          ACME_RESOLVER to
              CertificatesResolver(
                  Acme(
                      email = ACME_EMAIL,
                      storage = "$ACME_DIR/acme.json",
                      dnsChallenge = DnsChallenge(provider = "cloudflare"),
                  )
              )
      )

  private val entryPoints =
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
      )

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
            rbac = Rbac(namespaced = true),
            providers = providers,
            tolerations = onTheControlPlane,
            certificatesResolvers = acmeResolver,
            experimental = plugins,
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
            updateStrategy = oldPodFirst,
            // Not a LoadBalancer: its k3s svclb hides the client IP from GeoBlock and CrowdSec.
            ports = entryPoints,
            accessLog = AccessLogs(enabled = true, format = "json"),
            service =
                ChartService(ServiceSpec(type = "ClusterIP", ipFamilyPolicy = "PreferDualStack")),
        )

    HelmChart(Charts.TRAEFIK, values = values.toValues()) {
      Memory("traefik", typical = 128.Mi, max = 512.Mi)
      PodsOf("traefik") {
        ReachableFromAnywhere(HTTP_PORT, HTTPS_PORT)
        Reaches(Crowdsec.lapi, Internet.https)
        // Before it renews the certificate, it asks the name servers of the domain directly.
        Reaches(Internet.udp(DNS_PORT), Internet.tcp(DNS_PORT))
      }
    }

    DefaultTlsStore(resolver = ACME_RESOLVER, main = DOMAIN, sans = listOf("*.$DOMAIN"))

    // Cloudflare's Authenticated Origin Pulls. The certificate expires on 2031-12-29: without a
    // valid one, no proxied host answers.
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
