package namespaces.system.externaldns

import dsl.AppScope
import dsl.CustomResource
import dsl.pod.ClusterAccess
import dsl.pod.http
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.Deployment
import dsl.workloads.DeploymentStrategy
import platform.Cluster
import platform.DOMAIN
import platform.Namespace
import platform.NasApp
import platform.Port
import platform.PublicHost
import platform.StandardProbes
import versions.Images

/**
 * Creates in Cloudflare the DNS record of every annotated IngressRoute, and deletes it with the
 * IngressRoute. It only touches the records it owns, marked by a TXT record next to them.
 */
object ExternalDns : NasApp("external-dns", Namespace.SYSTEM) {
  override fun AppScope.declare(cluster: Cluster) {
    Deployment {
      strategy = DeploymentStrategy.RECREATE
      RunAs(65532, 65532)
      ClusterAccess {
        ListWatch("traefik.io", "ingressroutes", "ingressroutetcps", "ingressrouteudps")
      }
      Container(Images.EXTERNAL_DNS) {
        Args(
            "--source=traefik-proxy",
            "--provider=cloudflare",
            "--domain-filter=$DOMAIN",
            "--policy=sync",
            "--txt-owner-id=nas",
            "--cloudflare-proxied",
            "--events",
        )
        Port(7979)
        Env { SealedSecret(ExternalDnsSecret.entries) }
        NonRoot()
        Unprivileged()
        ReadOnlyRootFilesystem()
        StandardProbes(http("/healthz"))
      }
    }

    // Temporary: proves that a record is created, and deleted once this is gone.
    CustomResource(
        "traefik.io/v1alpha1",
        "IngressRoute",
        "dns-canary",
        mapOf(
            "entryPoints" to listOf("websecure"),
            "routes" to
                listOf(
                    mapOf(
                        "match" to "Host(`${PublicHost("dns-canary").name}`)",
                        "kind" to "Rule",
                        "services" to
                            listOf(mapOf("name" to "noop@internal", "kind" to "TraefikService")),
                    )
                ),
            "tls" to mapOf("store" to mapOf("name" to "default")),
        ),
        annotations = mapOf("external-dns.kubernetes.io/target" to PublicHost("nas").name),
    )
  }
}
