package namespaces.databases.postgres

import dsl.AppScope
import dsl.config.SecretRef
import dsl.config.get
import dsl.networking.ServiceRef
import dsl.pod.ContainerScope
import dsl.pod.EnvScope
import dsl.workloads.Schedule
import platform.NasDirectory
import platform.ScriptCronJob

private const val BACKUPS_DIR = "/backups"
private const val LOGICAL_DIR = "$BACKUPS_DIR/logical"

context(_: AppScope)
internal fun Backups(image: String, admin: SecretRef, server: ServiceRef) {
  BackupScript("logical-dump", Schedule.daily(hour = 1), image) {
    Env {
      Value("PGHOST", server.name)
      Value("LOGICAL_DIR", LOGICAL_DIR)
      PgPassword(admin)
    }
  }
  BackupScript("logical-prune", Schedule.daily(hour = 4), image) {
    Env { Value("LOGICAL_DIR", LOGICAL_DIR) }
  }

  // The target database and dump are parsed from the job (pod) name:
  // kubectl -n databases create job restore-<db>-<latest|YYYYMMDD> --from=cronjob/postgres-restore
  BackupScript("restore", Schedule.manual, image) {
    Env {
      Value("PGHOST", server.name)
      Value("LOGICAL_DIR", LOGICAL_DIR)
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
      // TODO [[Reorganizar el almacenamiento de data y cold-data]]: ColdData("backups")
      Mounts { NasDirectory("/cold-data/postgres-backups") at BACKUPS_DIR }
      content()
    }

/** libpq reads `PGPASSWORD`; the admin secret stores it as `POSTGRES_PASSWORD`. */
private fun EnvScope.PgPassword(admin: SecretRef) =
    "PGPASSWORD" from admin[PostgresAdminSecret.POSTGRES_PASSWORD]
