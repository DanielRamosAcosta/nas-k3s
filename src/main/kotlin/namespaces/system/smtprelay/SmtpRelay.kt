package namespaces.system.smtprelay

import dsl.AppScope
import dsl.config.ConfigMap
import dsl.networking.Reaches
import dsl.networking.Service
import dsl.pod.Memory
import dsl.pod.Mi
import dsl.pod.tcp
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.Deployment
import dsl.workloads.DeploymentStrategy
import platform.AppData
import platform.Cluster
import platform.Internet
import platform.MetricsPort
import platform.Namespace
import platform.NasApp
import platform.StandardProbes
import platform.Tmp
import versions.Images

object SmtpRelay : NasApp("smtp-relay", Namespace.SYSTEM) {
  private val api = service(SMTP_PORT)
  val mailer = Mailer(api)

  override fun AppScope.declare(cluster: Cluster) {
    val config = ConfigMap("maddy.conf", maddyConfig(SmtpRelaySecret.RELAYHOST_PASSWORD))
    val relay = Deployment {
      strategy = DeploymentStrategy.RECREATE
      Reaches(Internet.tcp(587))
      Container(Images.SMTP_RELAY) {
        Port("smtp", SMTP_PORT)
        MetricsPort(METRICS_PORT)
        Env { SealedSecret(SmtpRelaySecret.entries) }
        Mounts {
          config at "/data"
          AppData("maddy") at QUEUE_DIR
          Tmp()
        }
        Memory(typical = 64.Mi, max = 512.Mi)
        StandardProbes(tcp())
      }
    }
    Service(api, exposing = relay)
  }
}
