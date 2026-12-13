package namespaces.system.gluetun

import dsl.RootScope
import dsl.networking.Service
import dsl.networking.ServiceRef
import dsl.pod.tcp
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.Deployment
import dsl.workloads.DeploymentStrategy
import platform.App
import platform.Namespace
import platform.StandardProbes
import platform.Variables

/** An HTTP proxy whose traffic leaves the NAS through a ProtonVPN tunnel. */
context(_: RootScope)
fun Gluetun(image: String): ServiceRef =
    App("gluetun", Namespace.SYSTEM) {
      val gluetun = Deployment {
        strategy = DeploymentStrategy.RECREATE
        Container(image) {
          Port("http-proxy", 8888)
          Env {
            SealedSecret(GluetunSecret.entries)
            Variables(
                "FREE_ONLY" to "on",
                "HTTPPROXY" to "on",
                "VPN_SERVICE_PROVIDER" to "protonvpn",
            )
          }
          // Creating the tunnel device and its firewall rules needs full privileges.
          Privileged()
          StandardProbes(tcp())
        }
      }
      Service.exposing(gluetun)
    }
