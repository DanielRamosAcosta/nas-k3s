package dsl.prometheus

import dsl.pod.ContainerScope

/**
 * Asks Prometheus (through the prometheus.io annotations of the Service) to scrape [port] of this
 * container.
 */
fun ContainerScope.Scrape(port: Int, path: String = "/metrics") {
  check("prometheus.io/port" !in serviceAnnotations) { "Container '$name' scrapes several ports" }
  serviceAnnotations +=
      mapOf(
          "prometheus.io/scrape" to "true",
          "prometheus.io/port" to "$port",
          "prometheus.io/path" to path,
      )
}

/** The prometheus.io annotations of a pod scraped on its own [port], not through a Service. */
fun podScrapeAnnotations(port: Int) =
    mapOf("prometheus.io/scrape" to "true", "prometheus.io/port" to "$port")
