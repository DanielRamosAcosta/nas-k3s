package namespaces.system.sealedsecrets

import dsl.AppScope
import dsl.helm.HelmChart
import dsl.prometheus.Scrape
import platform.Cluster
import platform.Namespace
import platform.NasApp
import versions.Charts

object SealedSecrets : NasApp("sealed-secrets", Namespace.KUBE_SYSTEM) {
  override fun AppScope.declare(cluster: Cluster) {
    HelmChart(Charts.SEALED_SECRETS) { Scrape(service = "sealed-secrets-metrics", port = 8081) }
  }
}
