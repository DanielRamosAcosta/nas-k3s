package dsl.workloads

import dsl.AppScope
import dsl.config.ConfigMap
import dsl.config.ConfigMapRef
import dsl.pod.ContainerScope

context(scope: AppScope)
fun ScriptJob(
    purpose: String,
    image: String,
    script: String = "${scope.name}.$purpose.sh",
    content: ContainerScope.() -> Unit = {},
) {
  val configMap = ConfigMap(script)
  Job(purpose) { Container(image) { runningScript(configMap, content) } }
}

context(scope: AppScope)
fun ScriptCronJob(
    purpose: String,
    schedule: Schedule,
    image: String,
    script: String = "${scope.name}.$purpose.sh",
    content: ContainerScope.() -> Unit = {},
) {
  val configMap = ConfigMap(script)
  CronJob(purpose, schedule) { Container(image) { runningScript(configMap, content) } }
}

private fun ContainerScope.runningScript(script: ConfigMapRef, content: ContainerScope.() -> Unit) {
  content()
  RunScript(script)
}
