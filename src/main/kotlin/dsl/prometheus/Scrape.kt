package dsl.prometheus

import dsl.helm.HelmChartScope
import dsl.pod.ContainerScope
import dsl.pod.PodScope

/**
 * Asks Prometheus (through the prometheus.io annotations of the Service) to scrape [port] of this
 * container, which must also declare it.
 */
fun ContainerScope.Scrape(port: Int, path: String = "/metrics") {
  check("prometheus.io/port" !in serviceAnnotations) { "Container '$name' scrapes several ports" }
  serviceAnnotations += serviceScrapeAnnotations(port, path)
}

/** Asks Prometheus to scrape [port] of the chart's Service [service]. */
fun HelmChartScope.Scrape(service: String, port: Int, path: String = "/metrics") =
    Annotate("Service", service, serviceScrapeAnnotations(port, path))

private fun serviceScrapeAnnotations(port: Int, path: String) =
    mapOf(
        "prometheus.io/scrape" to "true",
        "prometheus.io/port" to "$port",
        "prometheus.io/path" to path,
    )

/** The prometheus.io annotations of a pod scraped on its own [port], not through a Service. */
fun podScrapeAnnotations(port: Int) =
    mapOf("prometheus.io/scrape" to "true", "prometheus.io/port" to "$port")

/**
 * Asks Prometheus to scrape [port] of each pod directly, for workloads without a Service. One of
 * its containers must declare it.
 */
fun PodScope.Scrape(port: Int) {
  defaults.podAnnotations += podScrapeAnnotations(port)
}
