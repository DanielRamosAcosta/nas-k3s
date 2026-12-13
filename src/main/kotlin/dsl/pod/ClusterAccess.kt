package dsl.pod

import dsl.K8sDsl
import dsl.objectMeta
import io.fabric8.kubernetes.api.model.ServiceAccountBuilder
import io.fabric8.kubernetes.api.model.rbac.ClusterRoleBindingBuilder
import io.fabric8.kubernetes.api.model.rbac.ClusterRoleBuilder
import io.fabric8.kubernetes.api.model.rbac.PolicyRule
import io.fabric8.kubernetes.api.model.rbac.PolicyRuleBuilder
import io.fabric8.kubernetes.api.model.rbac.RoleRefBuilder
import io.fabric8.kubernetes.api.model.rbac.SubjectBuilder

@K8sDsl
class ClusterAccessScope internal constructor() {
  internal val rules = mutableListOf<PolicyRule>()

  fun ListWatch(apiGroup: String, vararg resources: String) =
      Allow(apiGroup, resources.toList(), "list", "watch")

  fun Create(apiGroup: String, vararg resources: String) =
      Allow(apiGroup, resources.toList(), "create")

  fun Allow(apiGroup: String, resources: List<String>, vararg verbs: String) {
    rules +=
        PolicyRuleBuilder()
            .withApiGroups(apiGroup)
            .withResources(resources)
            .withVerbs(verbs.toList())
            .build()
  }

  /** Access to URLs of the API server that are no resource, like `/metrics`. */
  fun AllowUrls(urls: List<String>, vararg verbs: String) {
    rules += PolicyRuleBuilder().withNonResourceURLs(urls).withVerbs(verbs.toList()).build()
  }
}

/**
 * The pod runs as its own ServiceAccount, bound to a ClusterRole with [rules]; all three are named
 * after the workload.
 */
fun PodScope.ClusterAccess(rules: ClusterAccessScope.() -> Unit) {
  val access = ClusterAccessScope().apply(rules)
  val name = workloadName

  app.add(ServiceAccountBuilder().withMetadata(objectMeta(name)).build())
  app.add(ClusterRoleBuilder().withMetadata(objectMeta(name)).withRules(access.rules).build())
  app.add(
      ClusterRoleBindingBuilder()
          .withMetadata(objectMeta(name))
          .withRoleRef(
              RoleRefBuilder()
                  .withApiGroup("rbac.authorization.k8s.io")
                  .withKind("ClusterRole")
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
