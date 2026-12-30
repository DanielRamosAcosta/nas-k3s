package namespaces.databases.sqlite

/** An app whose state is in a SQLite database, which [Sqlite] backs up every night. */
interface UsesSqlite {
  val sqliteDatabase: SqliteDatabase
}

/** The database [file], inside the [directory] of the app's `/data/<app>`. */
class SqliteDatabase(val directory: String, val file: String)
