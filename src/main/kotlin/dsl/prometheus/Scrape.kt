package dsl.prometheus

import dsl.helm.HelmChartScope
import dsl.pod.ContainerScope
import dsl.pod.PodScope

fun ContainerScope.Scrape(port: Int, path: String = "/metrics") {
  check("prometheus.io/port" !in serviceAnnotations) { "Container '$name' scrapes several ports" }
  serviceAnnotations += serviceScrapeAnnotations(port, path)
}

fun HelmChartScope.Scrape(service: String, port: Int, path: String = "/metrics") =
    Annotate("Service", service, serviceScrapeAnnotations(port, path))

private fun serviceScrapeAnnotations(port: Int, path: String) =
    mapOf(
        "prometheus.io/scrape" to "true",
        "prometheus.io/port" to "$port",
        "prometheus.io/path" to path,
    )

fun podScrapeAnnotations(port: Int) =
    mapOf("prometheus.io/scrape" to "true", "prometheus.io/port" to "$port")

fun PodScope.Scrape(port: Int) {
  defaults.podAnnotations += podScrapeAnnotations(port)
}
