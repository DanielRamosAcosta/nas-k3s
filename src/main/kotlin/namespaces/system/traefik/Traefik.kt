package namespaces.system.traefik

import dsl.AppScope
import dsl.config.toValues
import dsl.helm.HelmChart
import dsl.networking.PodSelector
import dsl.networking.ReachableFromAnywhere
import dsl.networking.Reaches
import dsl.pod.Mi
import dsl.sealedsecrets.SealedSecret
import dsl.traefik.ClientAuth
import dsl.traefik.DefaultTlsOption
import dsl.traefik.DefaultTlsStore
import dsl.traefik.INGRESS_NAMESPACE
import dsl.traefik.IngressNamespace
import dsl.traefik.IngressSecret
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

/** Without it, Traefik waits forever for the nodes, which it may not list. */
private const val WITHOUT_NODES = "--providers.kubernetescrd.disableClusterScopeResources=true"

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

  private val onlyTheIngressNamespace =
      Providers(
          kubernetesCRD =
              KubernetesCrd(
                  namespaces = listOf(INGRESS_NAMESPACE),
                  allowExternalNameServices = true,
              ),
          kubernetesIngress = KubernetesIngress(enabled = false),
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
            // Its namespaced mode would also let it read the Secrets of this namespace.
            rbac = Rbac(enabled = false),
            providers = onlyTheIngressNamespace,
            additionalArguments = listOf(WITHOUT_NODES),
            priorityClassName = "system-cluster-critical",
            tolerations = onTheControlPlane,
            certificatesResolvers = acmeResolver,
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

    IngressNamespace(traefikServiceAccount = "traefik")
    DefaultTls()
  }

  context(_: AppScope)
  private fun DefaultTls() {
    DefaultTlsStore(resolver = ACME_RESOLVER, main = DOMAIN, sans = listOf("*.$DOMAIN"))

    // Cloudflare's Authenticated Origin Pulls. The certificate expires on 2031-12-29: without a
    // valid one, no proxied host answers.
    DefaultTlsOption(
        ClientAuth.REQUIRE,
        ca = IngressSecret(TraefikOriginPullCa.entries, purpose = "origin-pull-ca"),
    )
  }
}
