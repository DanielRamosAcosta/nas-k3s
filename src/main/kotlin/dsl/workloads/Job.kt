package dsl.workloads

import dsl.AppScope
import dsl.K8sDsl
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

context(scope: AppScope)
fun Job(
    purpose: String,
    restartPolicy: RestartPolicy = RestartPolicy.ON_FAILURE,
    content: PodScope.() -> Unit,
) {
  val name = "${scope.name}-$purpose"
  val pod = PodScope(scope, name, purpose).apply(content)

  KubeJob(
      scope.chart,
      "job-$name",
      KubeJobProps.builder()
          .metadata(ObjectMeta.builder().name(name).build())
          .spec(
              JobSpec.builder()
                  .template(pod.buildTemplate(restartPolicy = restartPolicy.value))
                  .build()
          )
          .build(),
  )
}

@K8sDsl
class CronJobScope
internal constructor(app: AppScope, workload: String, containerName: String, schedule: Schedule) :
    PodScope(app, workload, containerName) {
  private val manual = schedule == Schedule.manual
  var restartPolicy = if (manual) RestartPolicy.NEVER else RestartPolicy.ON_FAILURE
  var suspend: Boolean? = if (manual) true else null
  var historyLimit: Int? = 3
}

context(scope: AppScope)
fun CronJob(purpose: String, schedule: Schedule, content: CronJobScope.() -> Unit) {
  val name = "${scope.name}-$purpose"
  val cron = CronJobScope(scope, name, purpose, schedule).apply(content)

  KubeCronJob(
      scope.chart,
      "cronjob-$name",
      KubeCronJobProps.builder()
          .metadata(ObjectMeta.builder().name(name).build())
          .spec(
              CronJobSpec.builder()
                  .schedule(schedule.expression)
                  .suspend(cron.suspend)
                  .concurrencyPolicy("Forbid")
                  .successfulJobsHistoryLimit(cron.historyLimit)
                  .failedJobsHistoryLimit(cron.historyLimit)
                  .jobTemplate(
                      JobTemplateSpec.builder()
                          .spec(
                              JobSpec.builder()
                                  .template(
                                      cron.buildTemplate(
                                          labels = mapOf("name" to name),
                                          restartPolicy = cron.restartPolicy.value,
                                      )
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
