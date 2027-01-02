package namespaces.databases

import dsl.AppScope
import dsl.config.ConfigMap
import dsl.networking.Reaches
import dsl.networking.ServiceRef
import dsl.pod.ContainerScope
import dsl.pod.EnvScope
import dsl.pod.Gi
import dsl.pod.Memory
import dsl.pod.Mi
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

private const val DUMPS_DIR = "/dumps"
private val dumps = emptyDir("dumps")

private const val DATA_DIR = "/data"

context(_: AppScope)
internal fun ServerBackups(image: String, server: ServiceRef, connection: EnvScope.() -> Unit) {
  NightlyBackup(image, pod = { Reaches(server) }) { Env(connection) }

  val preRestore = ConfigMap("pre-restore.sh")
  val fetch = ConfigMap("fetch-dump.sh")
  val restore = ConfigMap("restore.sh")
  // restore.sh reads what to restore from the job's name: kubectl -n databases create job
  // restore-<db>-<latest|YYYYMMDD> --from=cronjob/<app>-restore
  CronJob("restore", Schedule.manual) {
    retries = 0
    Reaches(server)
    InitContainer("pre-restore", image) {
      Env {
        connection()
        PodName()
      }
      Dumps()
      RunScript(preRestore)
      Memory(typical = 64.Mi, max = 1.Gi)
    }
    InitContainer("fetch-dump", Images.RESTIC) {
      Dumps()
      ResticRepository()
      RunScript(fetch, shell = "/bin/sh")
      Memory(typical = 64.Mi, max = 1.Gi)
    }
    Container(image) {
      Env(connection)
      Dumps()
      RunScript(restore)
      Memory(typical = 64.Mi, max = 1.Gi)
    }
  }
}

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
    restartPolicy = RestartPolicy.NEVER
    retries = 0
    pod()
    InitContainer("dump", image) {
      content()
      Dumps()
      RunScript(dump, shell)
      Memory(typical = 64.Mi, max = 1.Gi)
    }
    Container(Images.RESTIC) {
      Dumps()
      ResticRepository()
      RunScript(backup, shell = "/bin/sh")
      Memory(typical = 64.Mi, max = 1.Gi)
    }
  }
}

/** Only for apps whose files can be copied while they run. */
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
      Memory(typical = 64.Mi, max = 1.Gi)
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
