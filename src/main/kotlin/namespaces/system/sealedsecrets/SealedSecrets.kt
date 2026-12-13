package namespaces.system.sealedsecrets

import dsl.RootScope
import dsl.helm.HelmChart
import dsl.prometheus.Scrape
import platform.App
import platform.Namespace

/** Unseals the SealedSecrets committed to git into the Secrets the pods read. */
context(_: RootScope)
fun SealedSecrets(chartVersion: String) =
    App("sealed-secrets", Namespace.KUBE_SYSTEM) {
      HelmChart(
          repo = "https://bitnami.github.io/sealed-secrets",
          chart = "sealed-secrets",
          version = chartVersion,
      ) {
        Scrape(service = "sealed-secrets-metrics", port = 8081)
      }
    }
