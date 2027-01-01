package namespaces.system.smtprelay

import dsl.networking.Reachable
import dsl.networking.ServiceRef
import platform.DOMAIN

internal const val MAIL_DOMAIN = "mail.$DOMAIN"

internal const val NAS_ADDRESS = "nas@$MAIL_DOMAIN"

/** Without TLS nor credentials: the mail does not leave the node until the relay sends it. */
class Mailer internal constructor(service: ServiceRef) : Reachable by service {
  val host = service.host
  val port = service.port
  val address = NAS_ADDRESS
  val name = "NAS"
  val sender = "$name <$address>"
}
