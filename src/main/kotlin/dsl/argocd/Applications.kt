package dsl.argocd

import dsl.RootScope
import dsl.customResource
import io.fabric8.kubernetes.api.model.ObjectMetaBuilder

/**
 * One Argo CD Application per app of the render, declared in the app [argocd] (app of apps): each
 * syncs its own directory of [repoUrl] at [revision] into the app's namespace, pruning what is no
 * longer declared and undoing changes made by hand.
 */
fun RootScope.Applications(argocd: String, repoUrl: String, revision: String) {
  val target = checkNotNull(apps.singleOrNull { it.name == argocd }) { "No app '$argocd'" }
  apps.forEach { app ->
    target.add(
        customResource(
            "argoproj.io/v1alpha1",
            "Application",
            ObjectMetaBuilder()
                .withName(app.name)
                .withFinalizers("resources-finalizer.argocd.argoproj.io")
                .build(),
            mapOf(
                "project" to "default",
                "source" to
                    mapOf("repoURL" to repoUrl, "targetRevision" to revision, "path" to app.name),
                "destination" to
                    mapOf(
                        "server" to "https://kubernetes.default.svc",
                        "namespace" to app.namespace,
                    ),
                "syncPolicy" to
                    mapOf(
                        "automated" to mapOf("prune" to true, "selfHeal" to true),
                        "syncOptions" to listOf("ServerSideApply=true", "CreateNamespace=true"),
                    ),
            ),
        )
    )
  }
}
