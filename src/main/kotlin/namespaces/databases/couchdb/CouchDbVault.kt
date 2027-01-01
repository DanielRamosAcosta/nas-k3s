package namespaces.databases.couchdb

/**
 * The database is named after its [members]: changing them means a new one and rebuilding the
 * vault.
 */
enum class CouchDbVault(vararg val members: CouchDbUser) {
  DANI(CouchDbUser.DANI),
  CRIS(CouchDbUser.CRIS),
  SHARED(CouchDbUser.CRIS, CouchDbUser.DANI);

  val database = "vault-" + members.joinToString("-") { it.role }
}
