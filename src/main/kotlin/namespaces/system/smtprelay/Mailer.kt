package namespaces.system.smtprelay

import dsl.networking.ServiceRef
import platform.DOMAIN

internal const val MAIL_DOMAIN = "mail.$DOMAIN"

/** The NAS mailbox at Mailgun: the relay logs in as it, and the apps send from it. */
internal const val NAS_ADDRESS = "nas@$MAIL_DOMAIN"

/**
 * How the apps send mail: through the relay, with no credentials of their own. The relay speaks
 * STARTTLS with a self-signed certificate, so clients skip its verification.
 */
class Mailer internal constructor(service: ServiceRef) {
  val host = service.host
  val port = service.port
  val address = NAS_ADDRESS
  val name = "NAS"
  val sender = "$name <$address>"
}
