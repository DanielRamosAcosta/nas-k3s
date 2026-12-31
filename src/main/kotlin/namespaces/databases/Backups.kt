package namespaces.databases

import dsl.AppScope
import dsl.config.ConfigMap
import dsl.pod.ContainerScope
import dsl.pod.EnvScope
import dsl.pod.PodScope
import dsl.pod.emptyDir
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.CronJob
import dsl.workloads.RestartPolicy
import dsl.workloads.Schedule
import platform.AppData
import platform.ColdData
import platform.RunScript
import platform.Tmp
import versions.Images

/** Where the containers of a job hand the dumps over to each other. */
private const val DUMPS_DIR = "/dumps"
private val dumps = emptyDir("dumps")

private const val DATA_DIR = "/data"

/**
 * Nightly backup and manual restore of every database of a server, one by one: its `dump.sh`,
 * `pre-restore.sh` and `restore.sh`, which run on its own [image]. [connection] gives them its host
 * and admin password.
 */
context(_: AppScope)
internal fun ServerBackups(image: String, connection: EnvScope.() -> Unit) {
  NightlyBackup(image) { Env(connection) }

  val preRestore = ConfigMap("pre-restore.sh")
  val fetch = ConfigMap("fetch-dump.sh")
  val restore = ConfigMap("restore.sh")
  // The target database and dump are parsed from the job (pod) name:
  // kubectl -n databases create job restore-<db>-<latest|YYYYMMDD> --from=cronjob/<app>-restore
  CronJob("restore", Schedule.manual) {
    retries = 0
    InitContainer("pre-restore", image) {
      Env {
        connection()
        PodName()
      }
      Dumps()
      RunScript(preRestore)
    }
    InitContainer("fetch-dump", Images.RESTIC) {
      Dumps()
      ResticRepository()
      RunScript(fetch, shell = "/bin/sh")
    }
    Container(image) {
      Env(connection)
      Dumps()
      RunScript(restore)
    }
  }
}

/**
 * CronJob `<app>-backup`: the app's `dump.sh` leaves a dump per database, which restic saves in
 * `/cold-data/<app>/restic`.
 */
context(_: AppScope)
internal fun NightlyBackup(
    image: String,
    shell: String = "/bin/bash",
    pod: PodScope.() -> Unit = {},
    content: ContainerScope.() -> Unit,
) {
  val dump = ConfigMap("dump.sh")
  val backup = ConfigMap("backup.sh")

  CronJob("backup", Schedule.daily(hour = 1)) {
    // A retry would save again the databases that did not fail.
    restartPolicy = RestartPolicy.NEVER
    retries = 0
    pod()
    InitContainer("dump", image) {
      content()
      Dumps()
      RunScript(dump, shell)
    }
    Container(Images.RESTIC) {
      Dumps()
      ResticRepository()
      RunScript(backup, shell = "/bin/sh")
    }
  }
}

/**
 * CronJob `<app>-backup`: restic saves `/data/<app>` as it is in `/cold-data/<app>/restic`. Only
 * for apps whose files can be copied while they run.
 */
context(_: AppScope)
internal fun DirectoryBackup() {
  val backup = ConfigMap("backup.sh")

  CronJob("backup", Schedule.daily(hour = 1)) {
    restartPolicy = RestartPolicy.NEVER
    retries = 0
    Container(Images.RESTIC) {
      ResticRepository()
      Env { Value("DATA_DIR", DATA_DIR) }
      Mounts {
        Mount(AppData(), at = DATA_DIR, readOnly = true)
        Tmp()
      }
      RunScript(backup, shell = "/bin/sh")
    }
  }
}

private fun ContainerScope.Dumps() {
  Env { Value("DUMPS_DIR", DUMPS_DIR) }
  Mounts {
    dumps at DUMPS_DIR
    Tmp()
  }
}

private fun ContainerScope.ResticRepository() {
  Env {
    Value("RESTIC_REPOSITORY", "/restic")
    Value("RESTIC_HOST", app.name)
    Secret(with(app) { SealedSecret(ResticSecret.entries, "restic", clusterWide = true) })
  }
  Mounts { ColdData("restic") at "/restic" }
}
