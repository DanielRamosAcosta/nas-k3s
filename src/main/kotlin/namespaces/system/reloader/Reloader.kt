package namespaces.system.reloader

import dsl.RootScope
import dsl.helm.HelmChart
import platform.App
import platform.Namespace

/** Restarts the workloads annotated for it when a ConfigMap or Secret they use changes. */
context(_: RootScope)
fun Reloader(chartVersion: String) =
    App("reloader", Namespace.KUBE_SYSTEM) {
      HelmChart(
          repo = "https://stakater.github.io/stakater-charts",
          chart = "reloader",
          version = chartVersion,
      ) {}
    }
