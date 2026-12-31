package dsl.argocd

import dsl.pod.PodScope

/** Runs the Job after every sync of its Application, deleting the previous run first. */
fun PodScope.PostSyncHook() {
  // Argo CD finds the previous run by its name.
  defaults.nameByContent = false
  defaults.annotations +=
      mapOf(
          "argocd.argoproj.io/hook" to "PostSync",
          "argocd.argoproj.io/hook-delete-policy" to "BeforeHookCreation",
      )
}
