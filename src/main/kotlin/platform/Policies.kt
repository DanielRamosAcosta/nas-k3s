package platform

import dsl.WorkloadKind
import dsl.WorkloadPolicy
import dsl.argocd.RecreateJobsOnChange
import dsl.reloader.ReloadOnConfigChange

/** Pods reach services through DNS; the legacy `<SVC>_PORT=tcp://…` variables only collide. */
val NoServiceLinks = WorkloadPolicy { enableServiceLinks = false }

/**
 * The selector label the cluster was built with (ksonnet-util). A selector is immutable, so
 * changing it would mean recreating every workload; CronJob pods carry it too, like the others.
 */
val NameAsSelectorLabel = WorkloadPolicy {
  selectorLabel = "name"
  if (kind == WorkloadKind.CRON_JOB) podLabels[selectorLabel] = name
}

/**
 * Scheduled jobs never overlap, and keep their last three failed runs for inspection, as many as
 * the successful ones Kubernetes keeps by default.
 */
val CronJobsOneAtATime = WorkloadPolicy {
  if (kind == WorkloadKind.CRON_JOB) {
    concurrencyPolicy = "Forbid"
    failedJobsHistoryLimit = 3
  }
}

/** Every app listed in [AppUser] runs as its own user, with no more privileges than it asks for. */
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
        RecreateJobsOnChange,
        LeastPrivilege,
    )
