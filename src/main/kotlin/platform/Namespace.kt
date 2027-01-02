package platform

import dsl.AppScope
import dsl.RootScope
import dsl.traefik.INGRESS_NAMESPACE

enum class Namespace(val value: String) {
  ARGOCD("argocd"),
  ARR("arr"),
  AUTH("auth"),
  BUSINESS("business"),
  COMMUNICATIONS("communications"),
  DATABASES("databases"),
  GAMES("games"),
  INGRESS(INGRESS_NAMESPACE),
  KUBE_SYSTEM("kube-system"),
  MEDIA("media"),
  MONITORING("monitoring"),
  SYSTEM("system"),
}

context(_: RootScope)
internal fun <T> App(name: String, namespace: Namespace, content: AppScope.() -> T): T =
    dsl.App(name, namespace.value, labels = mapOf("app" to name), content = content)
