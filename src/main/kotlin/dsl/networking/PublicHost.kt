package dsl.networking

const val DOMAIN = "danielramos.me"

class PublicHost(subdomain: String) {
  val name = "$subdomain.$DOMAIN"
  val url = "https://$name"
}
