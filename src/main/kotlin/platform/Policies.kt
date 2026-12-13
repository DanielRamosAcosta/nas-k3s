package platform

import dsl.WorkloadKind
import dsl.WorkloadPolicy
import dsl.argocd.RecreateJobsOnChange
import dsl.reloader.ReloadOnConfigChange

/** Pods reach services through DNS; the legacy `<SVC>_PORT=tcp://…` variables only collide. */
val NoServiceLinks = WorkloadPolicy { enableServiceLinks = false }

/** The workload shape the cluster was built with (ksonnet-util), kept so nothing drifts. */
val ClusterWorkloadDefaults = WorkloadPolicy {
  selectorLabel = "name"
  imagePullPolicy = "IfNotPresent"
  when (kind) {
    WorkloadKind.DEPLOYMENT -> {
      minReadySeconds = 10
      revisionHistoryLimit = 10
    }
    WorkloadKind.DAEMON_SET -> {
      minReadySeconds = 10
      explicitRollingUpdate = true
    }
    WorkloadKind.STATEFUL_SET -> explicitRollingUpdate = true
    WorkloadKind.CRON_JOB -> podLabels[selectorLabel] = name
    WorkloadKind.JOB -> {}
  }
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

val NasPolicies =
    listOf(
        ClusterWorkloadDefaults,
        NoServiceLinks,
        ReloadOnConfigChange,
        CronJobsOneAtATime,
        RecreateJobsOnChange,
    )
