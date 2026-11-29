package databases.postgres

import dsl.AppScope
import dsl.ContainerScope
import dsl.Schedule
import dsl.ScriptCronJob
import dsl.SealedSecretRef
import dsl.hostPath

private val backupStorage = hostPath("/cold-data/postgres-backups")

context(_: AppScope)
internal fun Backups(image: String, admin: SealedSecretRef) {
  BackupScript("logical-dump", Schedule.daily(hour = 1), image) { PgPasswordEnv(admin) }
  BackupScript("logical-prune", Schedule.daily(hour = 4), image)

  // The target database and dump are parsed from the job (pod) name:
  // kubectl -n databases create job restore-<db>-<latest|YYYYMMDD> --from=cronjob/postgres-restore
  BackupScript("restore", Schedule.manual, image) {
    PgPasswordEnv(admin)
    PodNameEnv()
  }
}

context(_: AppScope)
private fun BackupScript(
    purpose: String,
    schedule: Schedule,
    image: String,
    content: ContainerScope.() -> Unit = {},
) =
    ScriptCronJob(purpose, schedule, image) {
      Mount(backupStorage, "/backups")
      content()
    }

/** libpq reads `PGPASSWORD`; the admin secret stores it as `POSTGRES_PASSWORD`. */
private fun ContainerScope.PgPasswordEnv(admin: SealedSecretRef) =
    Env("PGPASSWORD", admin, key = "POSTGRES_PASSWORD")
