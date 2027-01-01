package dsl.workloads

import dsl.AppScope
import dsl.K8sDsl
import dsl.WorkloadDefaults
import dsl.WorkloadKind
import dsl.contentHash
import dsl.defaultsFor
import dsl.objectMeta
import dsl.pod.PodScope
import io.fabric8.kubernetes.api.model.batch.v1.CronJobBuilder
import io.fabric8.kubernetes.api.model.batch.v1.CronJobSpecBuilder
import io.fabric8.kubernetes.api.model.batch.v1.JobBuilder
import io.fabric8.kubernetes.api.model.batch.v1.JobSpecBuilder
import io.fabric8.kubernetes.api.model.batch.v1.JobTemplateSpecBuilder

enum class RestartPolicy(val value: String) {
  ON_FAILURE("OnFailure"),
  NEVER("Never"),
}

/**
 * A Job cannot be modified, so its name changes with its content and Argo CD runs the new one. Only
 * for what is safe to run again.
 */
context(scope: AppScope)
fun Job(
    purpose: String,
    restartPolicy: RestartPolicy = RestartPolicy.ON_FAILURE,
    content: PodScope.() -> Unit,
) {
  val defaults = scope.defaultsFor(WorkloadKind.JOB, workloadName(purpose))
  val pod = PodScope(scope, defaults, purpose).apply(content)
  scope.pods += pod.networked()

  val spec =
      JobSpecBuilder().withTemplate(pod.buildTemplate(emptyMap(), restartPolicy.value)).build()
  val name = if (defaults.nameByContent) "${defaults.name}-${contentHash(spec)}" else defaults.name

  scope.add(
      JobBuilder()
          .withMetadata(objectMeta(name, annotations = defaults.annotations))
          .withSpec(spec)
          .build()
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
  var retries: Int? = null
}

context(scope: AppScope)
fun CronJob(purpose: String, schedule: Schedule, content: CronJobScope.() -> Unit) {
  val defaults = scope.defaultsFor(WorkloadKind.CRON_JOB, workloadName(purpose))
  val cron = CronJobScope(scope, defaults, purpose, schedule).apply(content)
  scope.pods += cron.networked()

  scope.add(
      CronJobBuilder()
          .withMetadata(objectMeta(defaults.name))
          .withSpec(
              CronJobSpecBuilder()
                  .withSchedule(schedule.expression)
                  .withSuspend(cron.suspend)
                  .withConcurrencyPolicy(defaults.concurrencyPolicy)
                  .withFailedJobsHistoryLimit(cron.failedHistoryLimit)
                  .withJobTemplate(
                      JobTemplateSpecBuilder()
                          .withSpec(
                              JobSpecBuilder()
                                  .withBackoffLimit(cron.retries)
                                  .withTemplate(
                                      cron.buildTemplate(emptyMap(), cron.restartPolicy.value)
                                  )
                                  .build()
                          )
                          .build()
                  )
                  .build()
          )
          .build()
  )
}
