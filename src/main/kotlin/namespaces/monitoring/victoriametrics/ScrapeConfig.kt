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
                    // Its /metrics only answers callers the API server authorizes.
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
                // HTTP probe through blackbox-exporter, from the NAS: detects the ISP's blocks
                // (RST or timeout by SNI-DPI, the LaLiga case).
                probedThrough(
                    blackbox,
                    jobName = "blackbox-http",
                    module = BlackboxModule.HTTP_REACHABLE,
                    targets =
                        listOf(
                            // The LaLiga case: Cloudflare range 188.114.96.0/24.
                            "https://api.radarr.video",
                            // Same Cloudflare range, another SNI.
                            "https://whisparr.servarr.com",
                            // Healthy control: never blocked.
                            "https://www.google.com",
                        ),
                ),
                // DNS probe through blackbox-exporter: detects the gateway hijacking or blocking
                // DNS resolvers (DoH to 1.1.1.1).
                probedThrough(
                    blackbox,
                    "blackbox-dns",
                    module = BlackboxModule.DNS,
                    targets = listOf("1.1.1.1:53"),
                ),
            ),
    )

/** Each node's [path], through the API server's proxy, which needs the pod's token. */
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

/** Keeps the [kind]s annotated `prometheus.io/scrape: "true"`. */
private fun keepAnnotated(kind: String) =
    Relabel(
        sourceLabels = listOf("__meta_kubernetes_${kind}_annotation_prometheus_io_scrape"),
        action = "keep",
        regex = "true",
    )

/**
 * Keeps, of the targets discovered for each port a pod declares, the one the [kind]'s
 * `prometheus.io/port` annotation names. An undeclared port is never scraped.
 */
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

/**
 * The multi-target pattern: each target goes to [blackbox] as `?target=`, which probes it with
 * [module], and is relabelled back as the `instance`.
 */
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
