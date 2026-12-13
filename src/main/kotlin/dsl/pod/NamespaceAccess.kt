package dsl.pod

import dsl.K8sDsl
import dsl.objectMeta
import io.fabric8.kubernetes.api.model.ServiceAccountBuilder
import io.fabric8.kubernetes.api.model.rbac.PolicyRule
import io.fabric8.kubernetes.api.model.rbac.PolicyRuleBuilder
import io.fabric8.kubernetes.api.model.rbac.RoleBindingBuilder
import io.fabric8.kubernetes.api.model.rbac.RoleBuilder
import io.fabric8.kubernetes.api.model.rbac.RoleRefBuilder
import io.fabric8.kubernetes.api.model.rbac.SubjectBuilder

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
        PolicyRuleBuilder()
            .withApiGroups(apiGroup)
            .withResources(resources)
            .withVerbs(verbs.toList())
            .withResourceNames(names)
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

  app.add(ServiceAccountBuilder().withMetadata(objectMeta(name)).build())
  app.add(RoleBuilder().withMetadata(objectMeta(name)).withRules(access.rules).build())
  app.add(
      RoleBindingBuilder()
          .withMetadata(objectMeta(name))
          .withRoleRef(
              RoleRefBuilder()
                  .withApiGroup("rbac.authorization.k8s.io")
                  .withKind("Role")
                  .withName(name)
                  .build()
          )
          .withSubjects(
              SubjectBuilder()
                  .withKind("ServiceAccount")
                  .withName(name)
                  .withNamespace(app.namespace)
                  .build()
          )
          .build()
  )
  serviceAccount = name
}
