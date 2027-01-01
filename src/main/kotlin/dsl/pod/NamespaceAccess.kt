package dsl.pod

import dsl.K8sDsl
import dsl.networking.ApiServer
import dsl.networking.Reaches
import dsl.objectMeta
import io.fabric8.kubernetes.api.model.ServiceAccountBuilder
import io.fabric8.kubernetes.api.model.rbac.PolicyRule
import io.fabric8.kubernetes.api.model.rbac.PolicyRuleBuilder
import io.fabric8.kubernetes.api.model.rbac.RoleBindingBuilder
import io.fabric8.kubernetes.api.model.rbac.RoleBuilder

@K8sDsl
class NamespaceAccessScope internal constructor() {
  internal val rules = mutableListOf<PolicyRule>()

  fun ListWatch(apiGroup: String, vararg resources: String) =
      Allow(apiGroup, resources.toList(), "list", "watch")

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

fun PodScope.NamespaceAccess(rules: NamespaceAccessScope.() -> Unit) {
  val access = NamespaceAccessScope().apply(rules)
  val name = workloadName

  app.add(ServiceAccountBuilder().withMetadata(objectMeta(name)).build())
  app.add(RoleBuilder().withMetadata(objectMeta(name)).withRules(access.rules).build())
  app.add(
      RoleBindingBuilder()
          .withMetadata(objectMeta(name))
          .withNewRoleRef("rbac.authorization.k8s.io", "Role", name)
          .addNewSubject(null, "ServiceAccount", name, app.namespace)
          .build()
  )
  serviceAccount = name
  Reaches(ApiServer)
}
