package dsl.argocd

import dsl.WorkloadKind
import dsl.WorkloadPolicy
import dsl.pod.PodScope

private const val SYNC_OPTIONS = "argocd.argoproj.io/sync-options"

/**
 * A Job's template is immutable, so any change to it (a new image, say) fails Argo CD's sync with
 * "field is immutable". `Replace=true` alone still clashes; `Force=true` makes Argo CD delete and
 * recreate the Job, which reruns it: only for Jobs safe to run again.
 */
val RecreateJobsOnChange = WorkloadPolicy {
  if (kind == WorkloadKind.JOB) annotations[SYNC_OPTIONS] = "Replace=true,Force=true"
}

/**
 * Runs the Job after every sync of its Application, deleting the previous run first; so it needs no
 * [RecreateJobsOnChange].
 */
fun PodScope.PostSyncHook() {
  defaults.annotations.remove(SYNC_OPTIONS)
  defaults.annotations +=
      mapOf(
          "argocd.argoproj.io/hook" to "PostSync",
          "argocd.argoproj.io/hook-delete-policy" to "BeforeHookCreation",
      )
}
