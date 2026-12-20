package namespaces.databases

import dsl.AppScope
import dsl.pod.EnvScope
import dsl.workloads.Schedule
import platform.ColdData
import platform.ScriptCronJob

private const val BACKUPS_DIR = "/backups"
private const val LOGICAL_DIR = "$BACKUPS_DIR/logical"

/**
 * Daily per-database dump (the server's `logical-dump.sh`), the namespace's shared GFS pruner and a
 * manual restore (the server's `restore.sh`), all under `/cold-data/<app>/backups/logical/<db>/`.
 * [connection] gives the scripts that talk to the server its host and admin password.
 */
context(_: AppScope)
internal fun LogicalBackups(image: String, connection: EnvScope.() -> Unit) {
  BackupScript("logical-dump", Schedule.daily(hour = 1), image, connection)
  BackupScript("logical-prune", Schedule.daily(hour = 4), image)

  // The target database and dump are parsed from the job (pod) name:
  // kubectl -n databases create job restore-<db>-<latest|YYYYMMDD> --from=cronjob/<app>-restore
  BackupScript("restore", Schedule.manual, image) {
    connection()
    PodName()
  }
}

context(_: AppScope)
private fun BackupScript(
    purpose: String,
    schedule: Schedule,
    image: String,
    env: EnvScope.() -> Unit = {},
) =
    ScriptCronJob(purpose, schedule, image) {
      Mounts { ColdData("backups") at BACKUPS_DIR }
      Env {
        Value("LOGICAL_DIR", LOGICAL_DIR)
        env()
      }
    }
