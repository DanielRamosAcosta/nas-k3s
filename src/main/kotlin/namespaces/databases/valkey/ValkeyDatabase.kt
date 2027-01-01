package namespaces.databases.valkey

import dsl.networking.Reachable
import dsl.networking.ServiceRef
import dsl.pod.EnvScope
import dsl.sealedsecrets.SealedSecret
import dsl.sealedsecrets.SharedSealedEntry

enum class ValkeyDatabase(val index: Int, internal val user: ValkeyUser) {
  /** Immich's default, so Immich sets no index. */
  IMMICH(0, ValkeyUser.IMMICH),
  ARGOCD(1, ValkeyUser.ARGOCD),
  WGER_CACHE(2, ValkeyUser.WGER),
  WGER_CELERY_BROKER(3, ValkeyUser.WGER),
  WGER_CELERY_BACKEND(4, ValkeyUser.WGER),
  NORZNAB(5, ValkeyUser.NORZNAB),
  SECURO(6, ValkeyUser.SECURO),
}

private const val PASSWORD_KEY = "VALKEY_PASSWORD"

class ValkeyConnection
internal constructor(private val service: ServiceRef, private val database: ValkeyDatabase) :
    Reachable by service {
  val host = service.host
  val index = database.index
  val username = database.user.username
  internal val url
    get() = "redis://$username:$($PASSWORD_KEY)@${service.endpoint}/$index"

  fun password() =
      SharedSealedEntry(PASSWORD_KEY, database.user.sealedPassword, "valkey", clusterWide = true)
}

/**
 * After the password they expand: Kubernetes only expands a variable declared before, and nothing
 * that comes from a ConfigMap.
 */
fun EnvScope.ValkeyUrls(vararg urls: Pair<String, ValkeyDatabase>) {
  val user = urls.map { (_, database) -> database.user }.distinct().single()
  val password = Valkey[user.databases.first()].password()
  Secret(with(app) { SealedSecret(password) })
  urls.forEach { (variable, database) -> Value(variable, Valkey[database].url) }
}
