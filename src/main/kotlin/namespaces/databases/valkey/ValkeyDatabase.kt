package namespaces.databases.valkey

import dsl.networking.ServiceRef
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

/** What an app needs to use its own Valkey database. */
class ValkeyConnection
internal constructor(service: ServiceRef, private val database: ValkeyDatabase) {
  val host = service.host
  val index = database.index
  val username = database.user.username

  /**
   * Kubernetes expands $(VALKEY_PASSWORD), so it needs [password] declared before, and a plain
   * value: it expands nothing in one that comes from a ConfigMap.
   */
  val url = "redis://$username:$($PASSWORD_KEY)@$host:${service.port}/$index"

  /** The user's password, which [SealedSecret] emits as `<app>-valkey-sealed-secret`. */
  fun password() =
      SharedSealedEntry(PASSWORD_KEY, database.user.sealedPassword, "valkey", clusterWide = true)

  private companion object {
    const val PASSWORD_KEY = "VALKEY_PASSWORD"
  }
}
