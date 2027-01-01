package namespaces.monitoring.kubestatemetrics

import dsl.AppScope
import dsl.networking.Unrestricted
import dsl.pod.ClusterAccess
import dsl.pod.ContainerScope
import dsl.pod.PodScope
import dsl.pod.http
import dsl.pod.probe
import platform.Exporter
import versions.Images

object KubeStateMetrics :
    Exporter(
        "kube-state-metrics",
        Images.KUBE_STATE_METRICS,
        port = 8080,
        probe = http("/healthz"),
        // VictoriaMetrics scrapes it from a dedicated job, with its ServiceAccount token.
        scrape = false,
    ) {
  override fun PodScope.pod() {
    ClusterAccess {
      ListWatch(
          "",
          "configmaps",
          "secrets",
          "nodes",
          "pods",
          "services",
          "serviceaccounts",
          "resourcequotas",
          "replicationcontrollers",
          "limitranges",
          "persistentvolumeclaims",
          "persistentvolumes",
          "namespaces",
          "endpoints",
      )
      ListWatch("apps", "statefulsets", "daemonsets", "deployments", "replicasets")
      ListWatch("batch", "cronjobs", "jobs")
      ListWatch("autoscaling", "horizontalpodautoscalers")
      ListWatch("policy", "poddisruptionbudgets")
      ListWatch("certificates.k8s.io", "certificatesigningrequests")
      ListWatch("discovery.k8s.io", "endpointslices")
      ListWatch("storage.k8s.io", "storageclasses", "volumeattachments")
      ListWatch(
          "admissionregistration.k8s.io",
          "mutatingadmissionpolicies",
          "mutatingadmissionpolicybindings",
          "mutatingwebhookconfigurations",
          "validatingadmissionpolicies",
          "validatingadmissionpolicybindings",
          "validatingwebhookconfigurations",
      )
      ListWatch("networking.k8s.io", "networkpolicies", "ingressclasses", "ingresses")
      ListWatch("coordination.k8s.io", "leases")
      ListWatch(
          "rbac.authorization.k8s.io",
          "clusterrolebindings",
          "clusterroles",
          "rolebindings",
          "roles",
      )
      Create("authentication.k8s.io", "tokenreviews")
      Create("authorization.k8s.io", "subjectaccessreviews")
    }
  }

  override fun AppScope.configure(): ContainerScope.() -> Unit {
    Unrestricted()
    return {
      // /metrics only answers callers whose token the API server authorizes for it (TokenReview
      // and SubjectAccessReview, hence the two Create rules).
      Args("--auth-filter")
    }
  }
}
