package namespaces.system.smtprelay

import dsl.AppScope
import dsl.networking.Service
import dsl.pod.exec
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.Deployment
import dsl.workloads.DeploymentStrategy
import platform.AppData
import platform.Cluster
import platform.DOMAIN
import platform.Namespace
import platform.NasApp
import platform.StandardProbes
import platform.Variables
import versions.Images

/** The only service holding the Mailgun credentials; every app sends its mail through it. */
object SmtpRelay : NasApp("smtp-relay", Namespace.SYSTEM) {
  private val api = service(587)
  val mailer = Mailer(api)

  override fun AppScope.declare(cluster: Cluster) {
    val relay = Deployment {
      strategy = DeploymentStrategy.RECREATE
      RunAsRoot(because = "Postfix drops from root to the user of each of its processes")
      Container(Images.SMTP_RELAY) {
        Port("smtp", 587)
        Env {
          SealedSecret(SmtpRelaySecret.entries)
          Variables(
              "ALLOWED_SENDER_DOMAINS" to "$DOMAIN $MAIL_DOMAIN",
              "LOG_FORMAT" to "json",
              "POSTFIX_message_size_limit" to 25 * 1024 * 1024,
              "POSTFIX_myhostname" to "smtp-relay",
              "POSTFIX_smtp_tls_security_level" to "encrypt",
              "RELAYHOST" to "smtp.eu.mailgun.org:587",
              "RELAYHOST_USERNAME" to NAS_ADDRESS,
          )
        }
        Mounts { AppData() at "/var/spool/postfix" }
        Unprivileged("CHOWN", "DAC_OVERRIDE", "FOWNER", "SETGID", "SETUID")
        WritableRootFilesystem(because = "it writes its configuration to /etc when it starts")
        StandardProbes(exec("/scripts/healthcheck.sh"))
      }
    }
    Service(api, exposing = relay)
  }
}
