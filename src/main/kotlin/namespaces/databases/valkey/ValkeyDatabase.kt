package namespaces.databases.valkey

import dsl.networking.ServiceRef

/** Valkey's numbered databases, one per use, so that no two apps share one by accident. */
enum class ValkeyDatabase(val index: Int) {
  /** Immich's default, so Immich sets no index. */
  IMMICH(0),
  ARGOCD(1),
  WGER_CACHE(2),
  WGER_CELERY_BROKER(3),
  WGER_CELERY_BACKEND(4),
  NORZNAB(5),
}

class ValkeyServer internal constructor(private val service: ServiceRef) {
  fun database(database: ValkeyDatabase) = ValkeyConnection(service, database)
}

/** What an app needs to use its own Valkey database. */
class ValkeyConnection internal constructor(service: ServiceRef, database: ValkeyDatabase) {
  val host = service.host
  val index = database.index
  val url = "redis://$host:${service.port}/${database.index}"
}
