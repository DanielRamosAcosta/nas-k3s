package namespaces.monitoring.kubestatemetrics

import dsl.RootScope
import dsl.pod.ClusterAccess
import dsl.pod.http
import dsl.pod.probe
import platform.Exporter

context(_: RootScope)
fun KubeStateMetrics(image: String) =
    Exporter(
        "kube-state",
        image,
        port = 8080,
        name = "kube-state-metrics",
        probe = http("/healthz"),
        pod = {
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
            ListWatch("storage.k8s.io", "storageclasses", "volumeattachments")
            ListWatch(
                "admissionregistration.k8s.io",
                "mutatingwebhookconfigurations",
                "validatingwebhookconfigurations",
            )
            ListWatch("networking.k8s.io", "networkpolicies", "ingresses")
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
        },
    )
