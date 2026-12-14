package platform

import dsl.AppScope
import dsl.config.ConfigMap
import dsl.config.ConfigMapRef
import dsl.pod.ContainerScope
import dsl.workloads.CronJob
import dsl.workloads.Job
import dsl.workloads.Schedule

/** Mounts [script] under /mnt/scripts and makes it the container command. */
fun ContainerScope.RunScript(script: ConfigMapRef, shell: String = "/bin/bash") {
  Mounts { script at "/mnt/scripts" }
  Command(shell, "/mnt/scripts/${script.fileName}")
}

/** Job `<app>-<purpose>` whose single container runs the app's `<purpose>.sh` (or [script]). */
context(scope: AppScope)
fun ScriptJob(
    purpose: String,
    image: String,
    script: String = "$purpose.sh",
    shell: String = "/bin/bash",
    content: ContainerScope.() -> Unit = {},
) {
  val configMap = ConfigMap(script)
  Job(purpose) { Container(image) { runningScript(configMap, shell, content) } }
}

/** CronJob `<app>-<purpose>` whose single container runs the app's `<purpose>.sh` (or [script]). */
context(scope: AppScope)
fun ScriptCronJob(
    purpose: String,
    schedule: Schedule,
    image: String,
    script: String = "$purpose.sh",
    content: ContainerScope.() -> Unit = {},
) {
  val configMap = ConfigMap(script)
  CronJob(purpose, schedule) { Container(image) { runningScript(configMap, content = content) } }
}

private fun ContainerScope.runningScript(
    script: ConfigMapRef,
    shell: String = "/bin/bash",
    content: ContainerScope.() -> Unit,
) {
  content()
  RunScript(script, shell)
}
