package namespaces.system.reloader

/**
 * The subset of the `reloader` chart's values we set; every other one keeps the chart's default.
 * Reference:
 * https://github.com/stakater/Reloader/blob/master/deployments/kubernetes/chart/reloader/values.yaml
 */
internal data class ReloaderValues(val reloader: ReloaderSettings)

internal data class ReloaderSettings(
    /** Also mounts a writable `/tmp`. */
    val readOnlyRootFileSystem: Boolean,
    val deployment: ReloaderDeployment,
)

internal data class ReloaderDeployment(val containerSecurityContext: ContainerSecurity)

internal data class ContainerSecurity(
    val allowPrivilegeEscalation: Boolean,
    val readOnlyRootFilesystem: Boolean,
    val capabilities: Capabilities,
)

internal data class Capabilities(val drop: List<String>)
