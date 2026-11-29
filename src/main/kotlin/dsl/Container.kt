package dsl

import imports.k8s.Capabilities
import imports.k8s.Container
import imports.k8s.ContainerPort
import imports.k8s.EnvVar
import imports.k8s.Probe
import imports.k8s.SecurityContext
import imports.k8s.VolumeMount

data class NamedPort(val name: String, val number: Int)

@K8sDsl
class ContainerScope
internal constructor(
    internal val app: AppScope,
    internal val workload: String,
    internal val name: String,
    private val image: String,
) {
  var imagePullPolicy = "IfNotPresent"

  internal val ports = mutableListOf<NamedPort>()
  private var command: List<String>? = null
  private var args: List<String>? = null
  internal val env = mutableListOf<EnvVar>()
  internal val mounts = mutableListOf<MountPoint>()
  private var securityContext: SecurityContext? = null
  private var readiness: Probe? = null
  private var liveness: Probe? = null
  private var startup: Probe? = null

  fun Command(vararg command: String) {
    this.command = command.toList()
  }

  fun Args(vararg args: String) {
    this.args = args.toList()
  }

  fun Port(number: Int) = Port("http", number)

  fun Port(name: String, number: Int) {
    ports += NamedPort(name, number)
  }

  fun Env(content: EnvScope.() -> Unit) {
    EnvScope(this).content()
  }

  fun Mounts(content: MountsScope.() -> Unit) {
    MountsScope(this).content()
  }

  fun RunScript(script: ConfigMapRef, shell: String = "/bin/bash") {
    Mounts { File(script, "/mnt/scripts") }
    Command(shell, "/mnt/scripts/${script.fileName}")
  }

  fun Unprivileged() {
    securityContext =
        SecurityContext.builder()
            .allowPrivilegeEscalation(false)
            .capabilities(Capabilities.builder().drop(listOf("ALL")).build())
            .build()
  }

  fun Readiness(action: ProbeAction) {
    readiness = readinessProbe(action)
  }

  fun Liveness(action: ProbeAction) {
    liveness = livenessProbe(action)
  }

  fun Startup(action: ProbeAction) {
    startup = startupProbe(action)
  }

  fun StandardProbes(action: ProbeAction) {
    Readiness(action)
    Liveness(action)
  }

  fun ProbesWithStartup(action: ProbeAction) {
    Readiness(action)
    Liveness(action)
    Startup(action)
  }

  /** No liveness probe: a database must never be killed for being slow to answer. */
  fun StatefulProbes(action: ProbeAction) {
    Readiness(action)
    Startup(action)
  }

  internal fun build(volumeName: (Volume) -> String): Container =
      Container.builder()
          .name(name)
          .image(image)
          .imagePullPolicy(imagePullPolicy)
          .command(command)
          .args(args)
          .env(env.ifEmpty { null })
          .ports(
              ports
                  .map { ContainerPort.builder().name(it.name).containerPort(it.number).build() }
                  .ifEmpty { null }
          )
          .volumeMounts(
              mounts
                  .map {
                    VolumeMount.builder()
                        .name(volumeName(it.volume))
                        .mountPath(it.path)
                        .subPath(it.subPath)
                        .readOnly(if (it.readOnly) true else null)
                        .build()
                  }
                  .ifEmpty { null }
          )
          .securityContext(securityContext)
          .readinessProbe(readiness)
          .livenessProbe(liveness)
          .startupProbe(startup)
          .build()
}
