package namespaces.system.traefik

import dsl.AppScope
import dsl.RootScope
import dsl.config.toValues
import dsl.helm.HelmChart
import dsl.sealedsecrets.SealedSecret
import namespaces.system.crowdsec.CrowdsecLapi
import org.cdk8s.ApiObject
import org.cdk8s.ApiObjectMetadata
import org.cdk8s.ApiObjectProps
import org.cdk8s.JsonPatch
import platform.App
import platform.CLOUDFLARE_EDGES
import platform.DOMAIN
import platform.Namespace
import platform.TraefikPlugin

private const val ACME_RESOLVER = "letsencrypt"
private const val ACME_DIR = "/acme"

/** The NAS's entry point: terminates TLS and routes every public host to its Service. */
context(_: RootScope)
fun Traefik(chartVersion: String, acmeEmail: String, crowdsec: CrowdsecLapi) =
    App("traefik", Namespace.SYSTEM) {
      val cfToken = SealedSecret(TraefikCfDnsApiToken.entries, purpose = "cf-dns-api-token")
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
                                  email = acmeEmail,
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
                          Volume(
                              crowdsec.bouncerKey.name,
                              secret = SecretVolume(crowdsec.bouncerKey.name),
                          ),
                      )
                  ),
              additionalVolumeMounts =
                  listOf(
                      VolumeMount("acme", mountPath = ACME_DIR),
                      VolumeMount(
                          crowdsec.bouncerKey.name,
                          mountPath = crowdsec.bouncerKeyDir,
                          readOnly = true,
                      ),
                  ),
              // Trusting Cloudflare's edges as proxies gives X-Forwarded-For the real client IP of
              // the proxied hosts (logs, rate limits, CrowdSec).
              ports =
                  Ports(
                      web =
                          EntryPoint(
                              http =
                                  PortHttp(Redirections(RedirectionTarget("websecure", "https"))),
                              forwardedHeaders = ForwardedHeaders(CLOUDFLARE_EDGES),
                          ),
                      websecure =
                          EntryPoint(
                              forwardedHeaders = ForwardedHeaders(CLOUDFLARE_EDGES),
                              // The default 60s kills any upload slower than a minute (large Immich
                              // videos).
                              transport = Transport(RespondingTimeouts(readTimeout = "3600s")),
                          ),
                  ),
              // In JSON, so the per-request fields stay parseable in Loki.
              logs = Logs(AccessLogs(enabled = true, format = "json")),
              service =
                  ChartService(
                      ipFamilyPolicy = "PreferDualStack",
                      // k3s's default Cluster policy SNATs the traffic to the node's CNI gateway,
                      // hiding the client IP from GeoBlock and CrowdSec. On a single node, Local
                      // costs nothing.
                      spec = ServiceSpec(externalTrafficPolicy = "Local"),
                  ),
          )

      HelmChart(
          repo = "https://helm.traefik.io/traefik",
          chart = "traefik",
          version = chartVersion,
          values = toValues(values),
      ) {}

      // The default store serves a Let's Encrypt wildcard, which both the Cloudflare-proxied hosts
      // and the ones exposed directly accept.
      DefaultTlsStore(resolver = ACME_RESOLVER, main = DOMAIN, sans = listOf("*.$DOMAIN"))
    }

context(scope: AppScope)
private fun DefaultTlsStore(resolver: String, main: String, sans: List<String>) {
  ApiObject(
          scope.chart,
          "tlsstore-default",
          ApiObjectProps.builder()
              .apiVersion("traefik.io/v1alpha1")
              .kind("TLSStore")
              .metadata(ApiObjectMetadata.builder().name("default").build())
              .build(),
      )
      .addJsonPatch(
          JsonPatch.add(
              "/spec",
              mapOf(
                  "defaultGeneratedCert" to
                      mapOf(
                          "resolver" to resolver,
                          "domain" to mapOf("main" to main, "sans" to sans),
                      )
              ),
          )
      )
}
