package namespaces.databases.sqlite

interface UsesSqlite {
  val sqliteDatabase: SqliteDatabase
}

class SqliteDatabase(val directory: String, val file: String)
