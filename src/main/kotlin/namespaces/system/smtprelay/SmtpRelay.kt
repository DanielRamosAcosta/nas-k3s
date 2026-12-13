package namespaces.system.smtprelay

import dsl.RootScope
import dsl.networking.Service
import dsl.pod.HostPathType
import dsl.pod.exec
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.Deployment
import dsl.workloads.DeploymentStrategy
import platform.App
import platform.AppData
import platform.DOMAIN
import platform.Namespace
import platform.StandardProbes
import platform.Variables

/** The only service holding the Mailgun credentials; every app sends its mail through it. */
context(_: RootScope)
fun SmtpRelay(image: String): Mailer =
    App("smtp-relay", Namespace.SYSTEM) {
      val relay = Deployment {
        strategy = DeploymentStrategy.RECREATE
        Container(image) {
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
          Mounts { AppData(at = "/var/spool/postfix", type = HostPathType.DIRECTORY_OR_CREATE) }
          StandardProbes(exec("/scripts/healthcheck.sh"))
        }
      }
      Mailer(Service.exposing(relay))
    }
