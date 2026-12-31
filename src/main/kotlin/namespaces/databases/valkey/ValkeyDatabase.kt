package namespaces.databases.valkey

import dsl.networking.ServiceRef
import dsl.pod.EnvScope
import dsl.sealedsecrets.SealedSecret
import dsl.sealedsecrets.SharedSealedEntry

/** Valkey's numbered databases, one per use, so that no two apps share one by accident. */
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

/** What an app needs to use its own Valkey database. */
class ValkeyConnection
internal constructor(private val service: ServiceRef, private val database: ValkeyDatabase) {
  val host = service.host
  val index = database.index
  val username = database.user.username
  internal val url
    get() = "redis://$username:$($PASSWORD_KEY)@${service.endpoint}/$index"

  /** The user's password, which [SealedSecret] emits as `<app>-valkey-sealed-secret`. */
  fun password() =
      SharedSealedEntry(PASSWORD_KEY, database.user.sealedPassword, "valkey", clusterWide = true)
}

/**
 * Each variable with the URL of its database, all of the same app, after the password they expand:
 * Kubernetes only expands a variable declared before, and nothing that comes from a ConfigMap.
 */
fun EnvScope.ValkeyUrls(vararg urls: Pair<String, ValkeyDatabase>) {
  val user = urls.map { (_, database) -> database.user }.distinct().single()
  val password = Valkey[user.databases.first()].password()
  Secret(with(app) { SealedSecret(password) })
  urls.forEach { (variable, database) -> Value(variable, Valkey[database].url) }
}
