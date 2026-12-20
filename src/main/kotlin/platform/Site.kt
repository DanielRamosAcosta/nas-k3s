package platform

const val TIMEZONE = "Atlantic/Canary"
const val DOMAIN = "danielramos.me"

class PublicHost(subdomain: String) {
  val name = "$subdomain.$DOMAIN"
  val url = "https://$name"

  fun urls(vararg paths: String) = paths.map { "$url$it" }
}

/** Owner of the media library on the NAS: user 1000, group `users`. */
object MediaOwner {
  const val UID = 1000
  const val GID = 100

  /** How linuxserver.io-style images (and the Servarr apps) take their owner. */
  val linuxServerEnv = arrayOf("PUID" to UID, "PGID" to GID, "UMASK" to "002")

  /** hotio images already run as uid 1000 with umask 002; only the group differs. */
  val hotioEnv = arrayOf("PGID" to GID)
}
