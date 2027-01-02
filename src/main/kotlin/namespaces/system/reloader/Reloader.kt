package namespaces.system.reloader

import dsl.AppScope
import dsl.config.toValues
import dsl.helm.HelmChart
import dsl.pod.Mi
import platform.Cluster
import platform.Namespace
import platform.NasApp
import versions.Charts

object Reloader : NasApp("reloader", Namespace.KUBE_SYSTEM) {
  override fun AppScope.declare(cluster: Cluster) {
    val values =
        ReloaderValues(
            ReloaderSettings(
                readOnlyRootFileSystem = true,
                deployment =
                    ReloaderDeployment(
                        ContainerSecurity(
                            allowPrivilegeEscalation = false,
                            readOnlyRootFilesystem = true,
                            capabilities = Capabilities(drop = listOf("ALL")),
                        )
                    ),
            )
        )
    HelmChart(Charts.RELOADER, values = values.toValues()) {
      Memory("reloader-reloader", typical = 32.Mi, max = 256.Mi)
    }
  }
}
