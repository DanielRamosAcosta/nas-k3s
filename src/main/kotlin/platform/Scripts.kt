package platform

import dsl.AppScope
import dsl.config.ConfigMap
import dsl.config.ConfigMapRef
import dsl.pod.ContainerScope
import dsl.pod.Memory
import dsl.pod.Mi
import dsl.pod.PodScope
import dsl.workloads.CronJob
import dsl.workloads.Job
import dsl.workloads.Schedule

fun ContainerScope.RunScript(script: ConfigMapRef, shell: String = "/bin/bash") {
  Mounts { script at "/mnt/scripts" }
  Command(shell, "/mnt/scripts/${script.fileName}")
}

context(scope: AppScope)
fun ScriptJob(
    purpose: String,
    image: String,
    script: String = "$purpose.sh",
    shell: String = "/bin/bash",
    pod: PodScope.() -> Unit = {},
    content: ContainerScope.() -> Unit = {},
) {
  val configMap = ConfigMap(script)
  Job(purpose) {
    pod()
    Container(image) { runningScript(configMap, shell, content) }
  }
}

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
  Memory(typical = 32.Mi, max = 256.Mi)
  content()
  RunScript(script, shell)
}
