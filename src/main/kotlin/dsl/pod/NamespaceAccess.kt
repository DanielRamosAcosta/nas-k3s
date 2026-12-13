package dsl.pod

import dsl.K8sDsl
import org.cdk8s.plus33.k8s.KubeRole
import org.cdk8s.plus33.k8s.KubeRoleBinding
import org.cdk8s.plus33.k8s.KubeRoleBindingProps
import org.cdk8s.plus33.k8s.KubeRoleProps
import org.cdk8s.plus33.k8s.KubeServiceAccount
import org.cdk8s.plus33.k8s.KubeServiceAccountProps
import org.cdk8s.plus33.k8s.ObjectMeta
import org.cdk8s.plus33.k8s.PolicyRule
import org.cdk8s.plus33.k8s.RoleRef
import org.cdk8s.plus33.k8s.Subject

@K8sDsl
class NamespaceAccessScope internal constructor() {
  internal val rules = mutableListOf<PolicyRule>()

  fun ListWatch(apiGroup: String, vararg resources: String) =
      Allow(apiGroup, resources.toList(), "list", "watch")

  /** [verbs] on [resources], or only on the objects named [names] when given. */
  fun Allow(
      apiGroup: String,
      resources: List<String>,
      vararg verbs: String,
      names: List<String>? = null,
  ) {
    rules +=
        PolicyRule.builder()
            .apiGroups(listOf(apiGroup))
            .resources(resources)
            .verbs(verbs.toList())
            .resourceNames(names)
            .build()
  }
}

/**
 * The pod runs as its own ServiceAccount, bound to a Role of its namespace with [rules]; all three
 * are named after the workload.
 */
fun PodScope.NamespaceAccess(rules: NamespaceAccessScope.() -> Unit) {
  val access = NamespaceAccessScope().apply(rules)
  val name = workloadName
  val chart = app.chart

  KubeServiceAccount(
      chart,
      "serviceaccount-$name",
      KubeServiceAccountProps.builder().metadata(ObjectMeta.builder().name(name).build()).build(),
  )
  KubeRole(
      chart,
      "role-$name",
      KubeRoleProps.builder()
          .metadata(ObjectMeta.builder().name(name).build())
          .rules(access.rules)
          .build(),
  )
  KubeRoleBinding(
      chart,
      "rolebinding-$name",
      KubeRoleBindingProps.builder()
          .metadata(ObjectMeta.builder().name(name).build())
          .roleRef(
              RoleRef.builder()
                  .apiGroup("rbac.authorization.k8s.io")
                  .kind("Role")
                  .name(name)
                  .build()
          )
          .subjects(
              listOf(
                  Subject.builder()
                      .kind("ServiceAccount")
                      .name(name)
                      .namespace(app.namespace)
                      .build()
              )
          )
          .build(),
  )
  serviceAccount = name
}
