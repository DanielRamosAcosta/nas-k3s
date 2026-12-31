package namespaces.databases.sqlite

import dsl.AppScope
import namespaces.databases.NightlyBackup
import platform.AppData
import platform.Cluster
import platform.Namespace
import platform.NasApp
import versions.Images

/** Nightly backup of the SQLite database of every [UsesSqlite] app. */
object Sqlite : NasApp("sqlite", Namespace.DATABASES) {
  private const val DATABASES_DIR = "/databases"

  override fun AppScope.declare(cluster: Cluster) {
    val databases =
        cluster.apps
            .mapNotNull { app -> (app as? UsesSqlite)?.let { app to it.sqliteDatabase } }
            .sortedBy { (app) -> app.name }

    // Navidrome's image is one the NAS already runs that ships the sqlite3 shell; it has no bash.
    NightlyBackup(
        Images.NAVIDROME,
        shell = "/bin/sh",
        pod = { RunAsRoot(because = "each database belongs to the user of its app") },
    ) {
      // CHOWN: SQLite gives the files it creates next to a database to the owner of the database.
      Unprivileged("CHOWN", "DAC_OVERRIDE")
      Env {
        Value(
            "DATABASES",
            databases.joinToString(" ") { (app, database) -> "${app.name}/${database.file}" },
        )
        Value("DATABASES_DIR", DATABASES_DIR)
      }
      Mounts {
        for ((app, database) in databases) {
          // Writable: reading a database in WAL mode needs its shared-memory file.
          AppData(app, database.directory) at "$DATABASES_DIR/${app.name}"
        }
      }
    }
  }
}
