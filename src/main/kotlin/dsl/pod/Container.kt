package dsl.pod

import dsl.AppScope
import dsl.K8sDsl
import io.fabric8.kubernetes.api.model.Container
import io.fabric8.kubernetes.api.model.ContainerBuilder
import io.fabric8.kubernetes.api.model.ContainerPortBuilder
import io.fabric8.kubernetes.api.model.EnvVar
import io.fabric8.kubernetes.api.model.VolumeMountBuilder

data class NamedPort(val name: String, val number: Int, val udp: Boolean = false)

@K8sDsl
class ContainerScope
internal constructor(
    internal val app: AppScope,
    internal val pod: PodScope,
    internal val name: String,
    private val image: String,
) {
  internal val ports = mutableListOf<NamedPort>()
  internal val env = mutableListOf<EnvVar>()
  internal val mounts = mutableListOf<MountPoint>()

  internal val serviceAnnotations = mutableMapOf<String, String>()

  private var command: List<String>? = null
  private var args: List<String>? = null
  private var terminationMessagePath: String? = null

  internal val security = ContainerSecurity(pod.defaults.restricted)
  internal val lifecycle = ContainerLifecycle()
  internal val resources = ContainerResources()
  internal val probes = ContainerProbes()

  fun Command(vararg command: String) {
    this.command = command.toList()
  }

  fun Args(vararg args: String) {
    this.args = args.toList()
  }

  fun Port(name: String, number: Int, udp: Boolean = false) {
    ports += NamedPort(name, number, udp)
  }

  fun Env(content: EnvScope.() -> Unit) {
    EnvScope(this).content()
  }

  fun Mounts(content: MountsScope.() -> Unit) {
    MountsScope(this).content()
  }

  fun TerminationMessagePath(path: String) {
    terminationMessagePath = path
  }

  internal fun build(volumeName: (Volume) -> String): Container =
      ContainerBuilder()
          .withName(name)
          .withImage(image)
          .withCommand(command)
          .withArgs(args)
          .withEnv(env.distinct())
          .withPorts(
              ports.map {
                ContainerPortBuilder()
                    .withName(it.name)
                    .withContainerPort(it.number)
                    .withProtocol(if (it.udp) "UDP" else null)
                    .build()
              }
          )
          .withVolumeMounts(
              mounts.map {
                VolumeMountBuilder()
                    .withName(volumeName(it.volume))
                    .withMountPath(it.path)
                    .withSubPath(it.subPath)
                    .withReadOnly(if (it.readOnly) true else null)
                    .build()
              }
          )
          .withSecurityContext(security.build())
          .withLifecycle(lifecycle.build())
          .withTerminationMessagePath(terminationMessagePath)
          .withResources(resources.build())
          .withReadinessProbe(probes.readiness?.build(::mainPort))
          .withLivenessProbe(probes.liveness?.build(::mainPort))
          .withStartupProbe(probes.startup?.build(::mainPort))
          .build()

  private fun mainPort(): Int =
      checkNotNull(ports.firstOrNull()) { "Container '$name' has no port for its probes" }.number
}
