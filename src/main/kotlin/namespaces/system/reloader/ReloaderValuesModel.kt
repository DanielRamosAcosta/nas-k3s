package namespaces.system.reloader

internal data class ReloaderValues(val reloader: ReloaderSettings)

internal data class ReloaderSettings(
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
