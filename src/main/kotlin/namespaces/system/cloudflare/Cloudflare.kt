package namespaces.system.cloudflare

import dsl.AppScope
import dsl.networking.Reaches
import dsl.pod.Memory
import dsl.pod.Mi
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.Deployment
import platform.Cluster
import platform.Internet
import platform.NAS_HOST
import platform.Namespace
import platform.NasApp
import platform.Variables
import versions.Images

object Cloudflare : NasApp("cloudflare", Namespace.SYSTEM) {
  override fun AppScope.declare(cluster: Cluster) {
    Deployment("ddns") {
      Reaches(Internet.https)
      Container(Images.CLOUDFLARE_DDNS) {
        Env {
          Variables("DOMAINS" to NAS_HOST.name, "PROXIED" to true)
          SealedSecret(CloudflareDdnsSecret.entries)
        }
        Memory(typical = 32.Mi, max = 256.Mi)
      }
    }
  }
}
