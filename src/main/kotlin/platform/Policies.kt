package platform

import dsl.WorkloadKind
import dsl.WorkloadPolicy
import dsl.reloader.ReloadOnConfigChange

/** Pods reach services through DNS; the legacy `<SVC>_PORT=tcp://…` variables only collide. */
val NoServiceLinks = WorkloadPolicy { enableServiceLinks = false }

/** A selector is immutable: changing this label means recreating every workload. */
val NameAsSelectorLabel = WorkloadPolicy {
  selectorLabel = "name"
  if (kind == WorkloadKind.CRON_JOB) podLabels[selectorLabel] = name
}

val CronJobsOneAtATime = WorkloadPolicy {
  if (kind == WorkloadKind.CRON_JOB) {
    concurrencyPolicy = "Forbid"
    failedJobsHistoryLimit = 3
  }
}

val LeastPrivilege = WorkloadPolicy {
  AppUser.of(app)?.let {
    user = it.uid
    restricted = true
  }
}

val NasPolicies =
    listOf(
        NameAsSelectorLabel,
        NoServiceLinks,
        ReloadOnConfigChange,
        CronJobsOneAtATime,
        LeastPrivilege,
    )
