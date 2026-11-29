package databases.postgres

import dsl.AppScope
import dsl.ContainerScope
import dsl.EnvScope
import dsl.Schedule
import dsl.ScriptCronJob
import dsl.SealedSecretRef

context(_: AppScope)
internal fun Backups(image: String, admin: SealedSecretRef) {
  BackupScript("logical-dump", Schedule.daily(hour = 1), image) { Env { PgPassword(admin) } }
  BackupScript("logical-prune", Schedule.daily(hour = 4), image)

  // The target database and dump are parsed from the job (pod) name:
  // kubectl -n databases create job restore-<db>-<latest|YYYYMMDD> --from=cronjob/postgres-restore
  BackupScript("restore", Schedule.manual, image) {
    Env {
      PgPassword(admin)
      PodName()
    }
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
      Mounts { HostPath("/cold-data/postgres-backups", at = "/backups") }
      content()
    }

/** libpq reads `PGPASSWORD`; the admin secret stores it as `POSTGRES_PASSWORD`. */
private fun EnvScope.PgPassword(admin: SealedSecretRef) =
    Secret("PGPASSWORD", admin, key = "POSTGRES_PASSWORD")
