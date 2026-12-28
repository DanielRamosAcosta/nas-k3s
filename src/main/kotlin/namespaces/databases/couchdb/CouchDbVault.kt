package namespaces.databases.couchdb

/**
 * An Obsidian vault: its own database, which only its [members] may use. The database is named
 * after them, so changing the members means a new database and a rebuild of the vault.
 */
enum class CouchDbVault(vararg val members: CouchDbUser) {
  DANI(CouchDbUser.DANI),
  CRIS(CouchDbUser.CRIS),
  SHARED(CouchDbUser.CRIS, CouchDbUser.DANI);

  val database = "vault-" + members.joinToString("-") { it.role }
}
