package dsl.argocd

import dsl.pod.PodScope

fun PodScope.PostSyncHook() {
  // Argo CD finds the previous run by its name.
  defaults.nameByContent = false
  defaults.annotations +=
      mapOf(
          "argocd.argoproj.io/hook" to "PostSync",
          "argocd.argoproj.io/hook-delete-policy" to "BeforeHookCreation",
      )
}
