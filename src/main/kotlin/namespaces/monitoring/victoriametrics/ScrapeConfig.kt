package namespaces.monitoring.victoriametrics

import dsl.networking.ServiceRef
import namespaces.monitoring.blackboxexporter.BlackboxModule

private const val SERVICE_ACCOUNT_DIR = "/var/run/secrets/kubernetes.io/serviceaccount"
private const val TOKEN = "$SERVICE_ACCOUNT_DIR/token"
private val clusterCa = TlsConfig(caFile = "$SERVICE_ACCOUNT_DIR/ca.crt")

internal fun scrapeConfig(nut: ServiceRef, blackbox: ServiceRef, kubeStateMetrics: ServiceRef) =
    ScrapeConfig(
        global = Global(scrapeInterval = "30s"),
        scrapeConfigs =
            listOf(
                // No kubernetes-apiservers job: on k3s every component shares one metrics registry,
                // so it would scrape exactly the same series as kubernetes-nodes.
                nodesThroughApiServer("kubernetes-nodes", "metrics"),
                ScrapeJob(
                    jobName = "kubernetes-pods",
                    kubernetesSdConfigs = listOf(KubernetesSdConfig(role = "pod")),
                    relabelConfigs =
                        listOf(
                            keepAnnotated("pod"),
                            Relabel(
                                sourceLabels =
                                    listOf("__meta_kubernetes_pod_annotation_prometheus_io_path"),
                                targetLabel = "__metrics_path__",
                                regex = "(.+)",
                            ),
                            annotatedPort("pod"),
                            Relabel(
                                action = "labelmap",
                                regex = "__meta_kubernetes_pod_label_(.+)",
                            ),
                            Relabel(
                                sourceLabels = listOf("__meta_kubernetes_namespace"),
                                targetLabel = "kubernetes_namespace",
                            ),
                            Relabel(
                                sourceLabels = listOf("__meta_kubernetes_pod_name"),
                                targetLabel = "kubernetes_pod_name",
                            ),
                        ),
                ),
                nodesThroughApiServer("kubernetes-cadvisor", "metrics/cadvisor"),
                ScrapeJob(
                    jobName = "kube-state-metrics",
                    kubernetesSdConfigs =
                        listOf(
                            KubernetesSdConfig(
                                role = "endpoints",
                                namespaces = Namespaces(listOf(kubeStateMetrics.namespace)),
                            )
                        ),
                    bearerTokenFile = TOKEN,
                    relabelConfigs =
                        listOf(
                            Relabel(
                                sourceLabels =
                                    listOf(
                                        "__meta_kubernetes_service_name",
                                        "__meta_kubernetes_endpoint_port_name",
                                    ),
                                action = "keep",
                                regex = "${kubeStateMetrics.name};metrics",
                            ),
                            *serviceLabels(),
                        ),
                ),
                ScrapeJob(
                    jobName = "kubernetes-service-endpoints",
                    kubernetesSdConfigs = listOf(KubernetesSdConfig(role = "endpoints")),
                    relabelConfigs =
                        listOf(
                            keepAnnotated("service"),
                            Relabel(
                                sourceLabels =
                                    listOf(
                                        "__meta_kubernetes_service_annotation_prometheus_io_scheme"
                                    ),
                                targetLabel = "__scheme__",
                                regex = "(https?)",
                            ),
                            Relabel(
                                sourceLabels =
                                    listOf(
                                        "__meta_kubernetes_service_annotation_prometheus_io_path"
                                    ),
                                targetLabel = "__metrics_path__",
                                regex = "(.+)",
                            ),
                            annotatedPort("service"),
                            *serviceLabels(),
                        ),
                ),
                ScrapeJob(
                    jobName = "nut-salicru",
                    metricsPath = "/ups_metrics",
                    staticConfigs =
                        listOf(
                            StaticConfig(
                                targets = listOf(nut.endpoint),
                                labels = mapOf("ups" to "salicru"),
                            )
                        ),
                    params = mapOf("ups" to listOf("salicru")),
                ),
                probedThrough(
                    blackbox,
                    jobName = "blackbox-http",
                    module = BlackboxModule.HTTP_REACHABLE,
                    targets =
                        listOf(
                            "https://api.radarr.video",
                            "https://whisparr.servarr.com",
                            "https://www.google.com",
                        ),
                ),
                probedThrough(
                    blackbox,
                    "blackbox-dns",
                    module = BlackboxModule.DNS,
                    targets = listOf("1.1.1.1:53"),
                ),
            ),
    )

private fun nodesThroughApiServer(jobName: String, path: String) =
    ScrapeJob(
        jobName = jobName,
        scheme = "https",
        tlsConfig = clusterCa,
        bearerTokenFile = TOKEN,
        kubernetesSdConfigs = listOf(KubernetesSdConfig(role = "node")),
        relabelConfigs =
            listOf(
                Relabel(action = "labelmap", regex = "__meta_kubernetes_node_label_(.+)"),
                Relabel(targetLabel = "__address__", replacement = "kubernetes.default.svc:443"),
                Relabel(
                    sourceLabels = listOf("__meta_kubernetes_node_name"),
                    regex = "(.+)",
                    targetLabel = "__metrics_path__",
                    replacement = "/api/v1/nodes/\${1}/proxy/$path",
                ),
            ),
    )

private fun keepAnnotated(kind: String) =
    Relabel(
        sourceLabels = listOf("__meta_kubernetes_${kind}_annotation_prometheus_io_scrape"),
        action = "keep",
        regex = "true",
    )

private fun annotatedPort(kind: String) =
    Relabel(
        sourceLabels =
            listOf(
                "__meta_kubernetes_${kind}_annotation_prometheus_io_port",
                "__meta_kubernetes_pod_container_port_number",
            ),
        action = "keep_if_equal",
    )

private fun serviceLabels() =
    arrayOf(
        Relabel(action = "labelmap", regex = "__meta_kubernetes_service_label_(.+)"),
        Relabel(
            sourceLabels = listOf("__meta_kubernetes_namespace"),
            targetLabel = "kubernetes_namespace",
        ),
        Relabel(
            sourceLabels = listOf("__meta_kubernetes_service_name"),
            targetLabel = "kubernetes_name",
        ),
    )

private fun probedThrough(
    blackbox: ServiceRef,
    jobName: String,
    module: BlackboxModule,
    targets: List<String>,
) =
    ScrapeJob(
        jobName = jobName,
        metricsPath = "/probe",
        params = mapOf("module" to listOf(module.key)),
        staticConfigs = listOf(StaticConfig(targets)),
        relabelConfigs =
            listOf(
                Relabel(sourceLabels = listOf("__address__"), targetLabel = "__param_target"),
                Relabel(sourceLabels = listOf("__param_target"), targetLabel = "instance"),
                Relabel(
                    targetLabel = "__address__",
                    replacement = blackbox.endpoint,
                ),
            ),
    )
