package platform

const val TIMEZONE = "Atlantic/Canary"
const val DOMAIN = "danielramos.me"

/**
 * `<subdomain>.danielramos.me`, whose DNS record external-dns creates once an IngressRoute uses it.
 * [proxied] = false exposes it directly, without Cloudflare in front.
 */
class PublicHost(subdomain: String, val proxied: Boolean = true) {
  val name = "$subdomain.$DOMAIN"
  val url = "https://$name"

  fun urls(vararg paths: String) = paths.map { "$url$it" }
}

/** The NAS itself: its record holds the public IP, and every other host is an alias of it. */
val NAS_HOST = PublicHost("nas")

/** Owner of the media library on the NAS: user 1000, group `users`. */
object MediaOwner {
  const val UID = 1000
  const val GID = 100

  /** How linuxserver.io-style images (and the Servarr apps) take their owner. */
  val linuxServerEnv = arrayOf("PUID" to UID, "PGID" to GID, "UMASK" to "002")

  /** hotio images already run as uid 1000 with umask 002; only the group differs. */
  val hotioEnv = arrayOf("PGID" to GID)
}
