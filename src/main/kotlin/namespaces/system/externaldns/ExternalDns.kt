package namespaces.system.externaldns

import dsl.AppScope
import dsl.networking.Reaches
import dsl.pod.ClusterAccess
import dsl.pod.http
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.Deployment
import dsl.workloads.DeploymentStrategy
import platform.Cluster
import platform.DOMAIN
import platform.Internet
import platform.Namespace
import platform.NasApp
import platform.Port
import platform.StandardProbes
import versions.Images

object ExternalDns : NasApp("external-dns", Namespace.SYSTEM) {
  override fun AppScope.declare(cluster: Cluster) {
    Deployment {
      strategy = DeploymentStrategy.RECREATE
      Reaches(Internet.https)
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
        StandardProbes(http("/healthz"))
      }
    }
  }
}
