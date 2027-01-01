package dsl.prometheus

import dsl.helm.HelmChartScope
import dsl.pod.ContainerScope
import dsl.pod.PodScope

internal const val SCRAPE_PORT = "prometheus.io/port"

fun ContainerScope.Scrape(port: Int, path: String = "/metrics") {
  check(SCRAPE_PORT !in serviceAnnotations) { "Container '$name' scrapes several ports" }
  serviceAnnotations += serviceScrapeAnnotations(port, path)
}

fun HelmChartScope.Scrape(service: String, port: Int, path: String = "/metrics") =
    Annotate("Service", service, serviceScrapeAnnotations(port, path))

internal fun scrapedPort(annotations: Map<String, String>) = annotations[SCRAPE_PORT]?.toInt()

private fun serviceScrapeAnnotations(port: Int, path: String) =
    mapOf(
        "prometheus.io/scrape" to "true",
        SCRAPE_PORT to "$port",
        "prometheus.io/path" to path,
    )

fun podScrapeAnnotations(port: Int) =
    mapOf("prometheus.io/scrape" to "true", SCRAPE_PORT to "$port")

fun PodScope.Scrape(port: Int) {
  defaults.podAnnotations += podScrapeAnnotations(port)
}
