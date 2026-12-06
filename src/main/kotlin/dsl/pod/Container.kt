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

data class NamedPort(
    val name: String,
    val number: Int,
    val scrapePath: String? = null,
    val udp: Boolean = false,
)

@K8sDsl
class ContainerScope
internal constructor(
    internal val app: AppScope,
    internal val pod: PodScope,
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
  private var allowPrivilegeEscalation: Boolean? = null
  private var dropAllCapabilities = false
  private var privileged: Boolean? = null
  private var readOnlyRootFilesystem: Boolean? = null
  private val requests = mutableMapOf<String, Quantity>()
  private val limits = mutableMapOf<String, Quantity>()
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

  fun Port(name: String, number: Int, scrape: Boolean = false, udp: Boolean = false) {
    ports += NamedPort(name, number, if (scrape) "/metrics" else null, udp)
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
    limits["squat.ai/dri"] = Quantity.fromString("1")
  }

  fun Requests(cpu: String, memory: String) {
    requests["cpu"] = Quantity.fromString(cpu)
    requests["memory"] = Quantity.fromString(memory)
  }

  fun Limits(cpu: String, memory: String) {
    limits["cpu"] = Quantity.fromString(cpu)
    limits["memory"] = Quantity.fromString(memory)
  }

  fun Unprivileged() {
    allowPrivilegeEscalation = false
    dropAllCapabilities = true
  }

  /** Full access to the host's devices (e.g. reading SMART data from the disks). */
  fun Privileged() {
    privileged = true
  }

  fun ReadOnlyRootFilesystem() {
    readOnlyRootFilesystem = true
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
          .env(env.distinct().ifEmpty { null })
          .ports(
              ports
                  .map {
                    ContainerPort.builder()
                        .name(it.name)
                        .containerPort(it.number)
                        .protocol(if (it.udp) "UDP" else null)
                        .build()
                  }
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
          .securityContext(
              if (
                  listOf(allowPrivilegeEscalation, privileged, readOnlyRootFilesystem).all {
                    it == null
                  } && !dropAllCapabilities
              )
                  null
              else
                  SecurityContext.builder()
                      .allowPrivilegeEscalation(allowPrivilegeEscalation)
                      .capabilities(
                          if (dropAllCapabilities)
                              Capabilities.builder().drop(listOf("ALL")).build()
                          else null
                      )
                      .privileged(privileged)
                      .readOnlyRootFilesystem(readOnlyRootFilesystem)
                      .build()
          )
          .resources(
              if (requests.isEmpty() && limits.isEmpty()) null
              else
                  ResourceRequirements.builder()
                      .requests(requests.ifEmpty { null })
                      .limits(limits.ifEmpty { null })
                      .build()
          )
          .readinessProbe(readiness?.invoke(::mainPort))
          .livenessProbe(liveness?.invoke(::mainPort))
          .startupProbe(startup?.invoke(::mainPort))
          .build()

  private fun mainPort(): Int =
      checkNotNull(ports.firstOrNull()) { "Container '$name' has no port for its probes" }.number
}
