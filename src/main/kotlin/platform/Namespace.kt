package platform

import dsl.AppScope
import dsl.RootScope

enum class Namespace(val value: String) {
  ARGOCD("argocd"),
  ARR("arr"),
  AUTH("auth"),
  BUSINESS("business"),
  COMMUNICATIONS("communications"),
  DATABASES("databases"),
  GAMES("games"),
  KUBE_SYSTEM("kube-system"),
  MEDIA("media"),
  MONITORING("monitoring"),
  SYSTEM("system"),
}

/** An app of the NAS: ArgoCD manages each one as its own Application, keyed by the `app` label. */
context(_: RootScope)
internal fun <T> App(name: String, namespace: Namespace, content: AppScope.() -> T): T =
    dsl.App(name, namespace.value, labels = mapOf("app" to name), content = content)
