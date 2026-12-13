package dsl.workloads

import dsl.AppScope
import dsl.K8sDsl
import dsl.WorkloadDefaults
import dsl.WorkloadKind
import dsl.defaultsFor
import dsl.pod.PodScope
import imports.k8s.CronJobSpec
import imports.k8s.JobSpec
import imports.k8s.JobTemplateSpec
import imports.k8s.KubeCronJob
import imports.k8s.KubeCronJobProps
import imports.k8s.KubeJob
import imports.k8s.KubeJobProps
import imports.k8s.ObjectMeta

enum class RestartPolicy(val value: String) {
  ON_FAILURE("OnFailure"),
  NEVER("Never"),
}

/** Job `<app>-<purpose>`; its container is named after the [purpose]. */
context(scope: AppScope)
fun Job(
    purpose: String,
    restartPolicy: RestartPolicy = RestartPolicy.ON_FAILURE,
    content: PodScope.() -> Unit,
) {
  val defaults = scope.defaultsFor(WorkloadKind.JOB, workloadName(purpose))
  val pod = PodScope(scope, defaults, purpose).apply(content)

  KubeJob(
      scope.chart,
      "job-${defaults.name}",
      KubeJobProps.builder()
          .metadata(
              ObjectMeta.builder()
                  .name(defaults.name)
                  .annotations(defaults.annotations.ifEmpty { null })
                  .build()
          )
          .spec(
              JobSpec.builder().template(pod.buildTemplate(emptyMap(), restartPolicy.value)).build()
          )
          .build(),
  )
}

@K8sDsl
class CronJobScope
internal constructor(
    app: AppScope,
    defaults: WorkloadDefaults,
    containerName: String,
    schedule: Schedule,
) : PodScope(app, defaults, containerName) {
  private val manual = schedule == Schedule.manual
  var restartPolicy = if (manual) RestartPolicy.NEVER else RestartPolicy.ON_FAILURE
  var suspend: Boolean? = if (manual) true else null
  var failedHistoryLimit: Int? = defaults.failedJobsHistoryLimit
}

/** CronJob `<app>-<purpose>`; its container is named after the [purpose]. */
context(scope: AppScope)
fun CronJob(purpose: String, schedule: Schedule, content: CronJobScope.() -> Unit) {
  val defaults = scope.defaultsFor(WorkloadKind.CRON_JOB, workloadName(purpose))
  val cron = CronJobScope(scope, defaults, purpose, schedule).apply(content)

  KubeCronJob(
      scope.chart,
      "cronjob-${defaults.name}",
      KubeCronJobProps.builder()
          .metadata(ObjectMeta.builder().name(defaults.name).build())
          .spec(
              CronJobSpec.builder()
                  .schedule(schedule.expression)
                  .suspend(cron.suspend)
                  .concurrencyPolicy(defaults.concurrencyPolicy)
                  .failedJobsHistoryLimit(cron.failedHistoryLimit)
                  .jobTemplate(
                      JobTemplateSpec.builder()
                          .spec(
                              JobSpec.builder()
                                  .template(
                                      cron.buildTemplate(emptyMap(), cron.restartPolicy.value)
                                  )
                                  .build()
                          )
                          .build()
                  )
                  .build()
          )
          .build(),
  )
}
