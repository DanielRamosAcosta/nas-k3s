package namespaces.system.gluetun

import dsl.AppScope
import dsl.networking.Service
import dsl.pod.HostPathType
import dsl.pod.tcp
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.Deployment
import dsl.workloads.DeploymentStrategy
import platform.Cluster
import platform.Namespace
import platform.NasApp
import platform.StandardProbes
import platform.Variables
import versions.Images

/** An HTTP proxy whose traffic leaves the NAS through a ProtonVPN tunnel. */
object Gluetun : NasApp("gluetun", Namespace.SYSTEM) {
  val api = service(8888)

  override fun AppScope.declare(cluster: Cluster) {
    val gluetun = Deployment {
      strategy = DeploymentStrategy.RECREATE
      // The tunnel's DNS never answers the cluster search domains, so with the default ndots:5
      // every external lookup first waits out three 2s timeouts on *.cluster.local.
      DnsOptions(ndots = 1)
      RunAsRoot(because = "it sets up the tunnel, its routes and its firewall")
      Container(Images.GLUETUN) {
        Port("http-proxy", 8888)
        Env {
          SealedSecret(GluetunSecret.entries)
          Variables(
              "FREE_ONLY" to "on",
              "HTTPPROXY" to "on",
              "VPN_SERVICE_PROVIDER" to "protonvpn",
          )
        }
        Mounts { HostPath("/dev/net/tun", type = HostPathType.CHAR_DEVICE) at "/dev/net/tun" }
        Unprivileged("CHOWN", "DAC_OVERRIDE", "FOWNER", "NET_ADMIN", "SETGID", "SETUID")
        WritableRootFilesystem(because = "it rewrites its own /etc")
        StandardProbes(tcp())
      }
    }
    Service(api, exposing = gluetun)
  }
}
