package dsl.argocd

import dsl.WorkloadKind
import dsl.WorkloadPolicy

/**
 * A Job's template is immutable, so any change to it (a new image, say) fails Argo CD's sync with
 * "field is immutable". `Replace=true` alone still clashes; `Force=true` makes Argo CD delete and
 * recreate the Job, which reruns it: only for Jobs safe to run again.
 */
val RecreateJobsOnChange = WorkloadPolicy {
  if (kind == WorkloadKind.JOB)
      annotations["argocd.argoproj.io/sync-options"] = "Replace=true,Force=true"
}
