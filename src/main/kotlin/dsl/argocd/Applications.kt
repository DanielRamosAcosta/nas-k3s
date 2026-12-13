package dsl.argocd

import dsl.RootScope
import org.cdk8s.ApiObject
import org.cdk8s.ApiObjectMetadata
import org.cdk8s.ApiObjectProps
import org.cdk8s.JsonPatch

/**
 * One Argo CD Application per app of the render, declared in the app [argocd] (app of apps): each
 * syncs its own directory of [repoUrl] at [revision] into the app's namespace, pruning what is no
 * longer declared and undoing changes made by hand.
 */
fun RootScope.Applications(argocd: String, repoUrl: String, revision: String) {
  val charts = app.charts
  val target = checkNotNull(charts.singleOrNull { it.node.id == argocd }) { "No app '$argocd'" }
  charts.forEach { chart ->
    val name = chart.node.id
    ApiObject(
            target,
            "application-$name",
            ApiObjectProps.builder()
                .apiVersion("argoproj.io/v1alpha1")
                .kind("Application")
                .metadata(
                    ApiObjectMetadata.builder()
                        .name(name)
                        .finalizers(listOf("resources-finalizer.argocd.argoproj.io"))
                        .build()
                )
                .build(),
        )
        .addJsonPatch(
            JsonPatch.add(
                "/spec",
                mapOf(
                    "project" to "default",
                    "source" to
                        mapOf("repoURL" to repoUrl, "targetRevision" to revision, "path" to name),
                    "destination" to
                        mapOf(
                            "server" to "https://kubernetes.default.svc",
                            "namespace" to chart.namespace,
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
