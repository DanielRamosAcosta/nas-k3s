package dsl.reloader

import dsl.WorkloadKind
import dsl.WorkloadPolicy

/**
 * Stakater Reloader restarts long-running workloads when a ConfigMap or Secret they use changes.
 */
val ReloadOnConfigChange = WorkloadPolicy {
  if (kind in setOf(WorkloadKind.DEPLOYMENT, WorkloadKind.STATEFUL_SET, WorkloadKind.DAEMON_SET))
      podAnnotations["reloader.stakater.com/auto"] = "true"
}
