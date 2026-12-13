package dsl.pod

import dsl.K8sDsl
import imports.k8s.KubeClusterRole
import imports.k8s.KubeClusterRoleBinding
import imports.k8s.KubeClusterRoleBindingProps
import imports.k8s.KubeClusterRoleProps
import imports.k8s.KubeServiceAccount
import imports.k8s.KubeServiceAccountProps
import imports.k8s.ObjectMeta
import imports.k8s.PolicyRule
import imports.k8s.RoleRef
import imports.k8s.Subject
import org.cdk8s.ApiObject
import org.cdk8s.JsonPatch

@K8sDsl
class ClusterAccessScope internal constructor() {
  internal val rules = mutableListOf<PolicyRule>()

  fun ListWatch(apiGroup: String, vararg resources: String) =
      Allow(apiGroup, resources.toList(), "list", "watch")

  fun Create(apiGroup: String, vararg resources: String) =
      Allow(apiGroup, resources.toList(), "create")

  fun Allow(apiGroup: String, resources: List<String>, vararg verbs: String) {
    rules +=
        PolicyRule.builder()
            .apiGroups(listOf(apiGroup))
            .resources(resources)
            .verbs(verbs.toList())
            .build()
  }

  /** Access to URLs of the API server that are no resource, like `/metrics`. */
  fun AllowUrls(urls: List<String>, vararg verbs: String) {
    rules += PolicyRule.builder().nonResourceUrLs(urls).verbs(verbs.toList()).build()
  }
}

/**
 * The pod runs as its own ServiceAccount, bound to a ClusterRole with [rules]; all three are named
 * after the workload.
 */
fun PodScope.ClusterAccess(rules: ClusterAccessScope.() -> Unit) {
  val access = ClusterAccessScope().apply(rules)
  val name = workloadName
  val chart = app.chart

  KubeServiceAccount(
      chart,
      "serviceaccount-$name",
      KubeServiceAccountProps.builder().metadata(ObjectMeta.builder().name(name).build()).build(),
  )
  KubeClusterRole(
          chart,
          "clusterrole-$name",
          KubeClusterRoleProps.builder()
              .metadata(ObjectMeta.builder().name(name).build())
              .rules(access.rules)
              .build(),
      )
      .clusterScoped()
  KubeClusterRoleBinding(
          chart,
          "clusterrolebinding-$name",
          KubeClusterRoleBindingProps.builder()
              .metadata(ObjectMeta.builder().name(name).build())
              .roleRef(
                  RoleRef.builder()
                      .apiGroup("rbac.authorization.k8s.io")
                      .kind("ClusterRole")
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
      .clusterScoped()
  serviceAccount = name
}

/** The chart gives every object its namespace; cluster-wide kinds must not carry one. */
private fun ApiObject.clusterScoped() = addJsonPatch(JsonPatch.remove("/metadata/namespace"))
