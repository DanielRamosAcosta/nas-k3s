package namespaces.system.cloudflare

import dsl.AppScope
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.Deployment
import platform.Cluster
import platform.Namespace
import platform.NasApp
import platform.PublicHost
import platform.Variables
import versions.Images

/** Keeps the NAS's DNS record pointing at its current public IP, behind Cloudflare's proxy. */
object Cloudflare : NasApp("cloudflare", Namespace.SYSTEM) {
  override fun AppScope.declare(cluster: Cluster) {
    Deployment("ddns") {
      Container(Images.CLOUDFLARE_DDNS) {
        Env {
          Variables("DOMAINS" to PublicHost("nas").name, "PROXIED" to true)
          SealedSecret(CloudflareDdnsSecret.entries)
        }
      }
    }
  }
}
