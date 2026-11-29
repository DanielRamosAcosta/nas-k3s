package dsl.pod

import dsl.AppScope
import dsl.K8sDsl
import dsl.config.ConfigMapRef
import imports.k8s.Capabilities
import imports.k8s.Container
import imports.k8s.ContainerPort
import imports.k8s.EnvVar
import imports.k8s.Probe
import imports.k8s.Quantity
import imports.k8s.ResourceRequirements
import imports.k8s.SecurityContext
import imports.k8s.VolumeMount
import kotlin.time.Duration

data class NamedPort(val name: String, val number: Int, val scrapePath: String? = null)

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
  private var resources: ResourceRequirements? = null
  private var readiness: ((() -> Int) -> Probe)? = null
  private var liveness: ((() -> Int) -> Probe)? = null
  private var startup: ((() -> Int) -> Probe)? = null

  fun Command(vararg command: String) {
    this.command = command.toList()
  }

  fun Args(vararg args: String) {
    this.args = args.toList()
  }

  fun Port(number: Int, scrape: Boolean = false) = Port("http", number, scrape)

  fun Port(name: String, number: Int, scrape: Boolean = false) {
    ports += NamedPort(name, number, if (scrape) "/metrics" else null)
  }

  /** Named `metrics` and scraped by Prometheus through the Service. */
  fun MetricsPort(number: Int, path: String = "/metrics") {
    ports += NamedPort("metrics", number, path)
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

  /** The host GPU (/dev/dri), shared through the generic device plugin. */
  fun Gpu() {
    resources =
        ResourceRequirements.builder()
            .limits(mapOf("squat.ai/dri" to Quantity.fromString("1")))
            .build()
  }

  fun Unprivileged() {
    securityContext =
        SecurityContext.builder()
            .allowPrivilegeEscalation(false)
            .capabilities(Capabilities.builder().drop(listOf("ALL")).build())
            .build()
  }

  fun Readiness(action: ProbeAction) {
    readiness = { mainPort -> readinessProbe(action, mainPort) }
  }

  fun Liveness(action: ProbeAction) {
    liveness = { mainPort -> livenessProbe(action, mainPort) }
  }

  fun Startup(action: ProbeAction, timeout: Duration = DEFAULT_STARTUP_TIMEOUT) {
    startup = { mainPort -> startupProbe(action, timeout, mainPort) }
  }

  fun StandardProbes(action: ProbeAction) {
    Readiness(action)
    Liveness(action)
  }

  fun ProbesWithStartup(action: ProbeAction, startupTimeout: Duration = DEFAULT_STARTUP_TIMEOUT) {
    Readiness(action)
    Liveness(action)
    Startup(action, startupTimeout)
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
          .resources(resources)
          .readinessProbe(readiness?.invoke(::mainPort))
          .livenessProbe(liveness?.invoke(::mainPort))
          .startupProbe(startup?.invoke(::mainPort))
          .build()

  private fun mainPort(): Int =
      checkNotNull(ports.firstOrNull()) { "Container '$name' has no port for its probes" }.number
}
