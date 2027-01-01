package platform

const val TIMEZONE = "Atlantic/Canary"
const val DOMAIN = "danielramos.me"

class PublicHost(subdomain: String, val proxied: Boolean = true) {
  val name = "$subdomain.$DOMAIN"
  val url = "https://$name"

  fun urls(vararg paths: String) = paths.map { "$url$it" }
}

val NAS_HOST = PublicHost("nas")
