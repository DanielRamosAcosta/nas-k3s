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
