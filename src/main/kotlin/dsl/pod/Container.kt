package dsl.pod

import dsl.AppScope
import dsl.K8sDsl
import io.fabric8.kubernetes.api.model.CapabilitiesBuilder
import io.fabric8.kubernetes.api.model.Container
import io.fabric8.kubernetes.api.model.ContainerBuilder
import io.fabric8.kubernetes.api.model.ContainerPortBuilder
import io.fabric8.kubernetes.api.model.EnvVar
import io.fabric8.kubernetes.api.model.ExecActionBuilder
import io.fabric8.kubernetes.api.model.Lifecycle
import io.fabric8.kubernetes.api.model.LifecycleBuilder
import io.fabric8.kubernetes.api.model.LifecycleHandlerBuilder
import io.fabric8.kubernetes.api.model.Probe
import io.fabric8.kubernetes.api.model.Quantity
import io.fabric8.kubernetes.api.model.ResourceRequirementsBuilder
import io.fabric8.kubernetes.api.model.SeccompProfileBuilder
import io.fabric8.kubernetes.api.model.SecurityContext
import io.fabric8.kubernetes.api.model.SecurityContextBuilder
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

  /** Annotations this container asks its Service to carry (e.g. a scraping integration's). */
  internal val serviceAnnotations = mutableMapOf<String, String>()

  private var command: List<String>? = null
  private var args: List<String>? = null
  private val restricted = pod.defaults.restricted
  private var allowPrivilegeEscalation: Boolean? = if (restricted) false else null
  private var keptCapabilities: List<String>? = if (restricted) emptyList() else null
  private var runtimeDefaultSeccomp = false
  private var privileged: Boolean? = null
  private var readOnlyRootFilesystem: Boolean? = if (restricted) true else null
  private var nonRoot: Boolean? = null
  private var terminationMessagePath: String? = null
  private var postStart: List<String>? = null
  private var preStop: List<String>? = null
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

  fun Port(name: String, number: Int, udp: Boolean = false) {
    ports += NamedPort(name, number, udp)
  }

  fun Env(content: EnvScope.() -> Unit) {
    EnvScope(this).content()
  }

  fun Mounts(content: MountsScope.() -> Unit) {
    MountsScope(this).content()
  }

  fun Requests(cpu: Quantity? = null, memory: Quantity? = null) {
    cpu?.let { requests["cpu"] = it }
    memory?.let { requests["memory"] = it }
  }

  fun Limits(cpu: Quantity? = null, memory: Quantity? = null) {
    cpu?.let { limits["cpu"] = it }
    memory?.let { limits["memory"] = it }
  }

  /** Limit on any resource, extended ones included (devices exposed by a device plugin…). */
  fun Limit(resource: String, quantity: Any) {
    limits[resource] = Quantity(quantity.toString())
  }

  /** No privilege escalation and no Linux capabilities, except the ones it must [keep]. */
  fun Unprivileged(vararg keep: String) {
    allowPrivilegeEscalation = false
    keptCapabilities = keep.toList()
  }

  /** The container runtime's default seccomp profile, which blocks the riskiest syscalls. */
  fun RuntimeDefaultSeccomp() {
    runtimeDefaultSeccomp = true
  }

  /** Full access to the host; it leaves nothing else to restrict but the root filesystem. */
  fun Privileged() {
    privileged = true
    allowPrivilegeEscalation = null
    keptCapabilities = null
  }

  fun ReadOnlyRootFilesystem() {
    readOnlyRootFilesystem = true
  }

  /** For images that write outside their volumes, in paths no volume can cover. */
  fun WritableRootFilesystem(because: String) {
    require(because.isNotBlank())
    readOnlyRootFilesystem = null
  }

  /** Refuses to start if the image would run as root. */
  fun NonRoot() {
    nonRoot = true
  }

  /** Where the kubelet mounts the file for the last words of the container, by default in /dev. */
  fun TerminationMessagePath(path: String) {
    terminationMessagePath = path
  }

  /** Runs [command] in the container right after it starts. */
  fun PostStart(vararg command: String) {
    postStart = command.toList()
  }

  /** Runs [command] in the container before it is stopped. */
  fun PreStop(vararg command: String) {
    preStop = command.toList()
  }

  fun Readiness(action: ProbeAction, timing: ProbeTiming = ProbeTiming()) {
    readiness = { mainPort -> probe(action, timing, mainPort) }
  }

  fun Liveness(action: ProbeAction, timing: ProbeTiming = ProbeTiming()) {
    liveness = { mainPort -> probe(action, timing, mainPort) }
  }

  fun Startup(action: ProbeAction, timing: ProbeTiming = ProbeTiming()) {
    startup = { mainPort -> probe(action, timing, mainPort) }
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
          .withSecurityContext(buildSecurityContext())
          .withLifecycle(buildLifecycle())
          .withTerminationMessagePath(terminationMessagePath)
          .withResources(
              if (requests.isEmpty() && limits.isEmpty()) null
              else ResourceRequirementsBuilder().addToRequests(requests).addToLimits(limits).build()
          )
          .withReadinessProbe(readiness?.invoke(::mainPort))
          .withLivenessProbe(liveness?.invoke(::mainPort))
          .withStartupProbe(startup?.invoke(::mainPort))
          .build()

  private fun buildSecurityContext(): SecurityContext? =
      if (
          listOf(
                  allowPrivilegeEscalation,
                  privileged,
                  readOnlyRootFilesystem,
                  keptCapabilities,
                  nonRoot,
              )
              .all { it == null } && !runtimeDefaultSeccomp
      )
          null
      else
          SecurityContextBuilder()
              .withAllowPrivilegeEscalation(allowPrivilegeEscalation)
              .withCapabilities(
                  keptCapabilities?.let {
                    CapabilitiesBuilder().withDrop("ALL").withAdd(it).build()
                  }
              )
              .withSeccompProfile(
                  if (runtimeDefaultSeccomp)
                      SeccompProfileBuilder().withType("RuntimeDefault").build()
                  else null
              )
              .withPrivileged(privileged)
              .withReadOnlyRootFilesystem(readOnlyRootFilesystem)
              .withRunAsNonRoot(nonRoot)
              .build()

  private fun buildLifecycle(): Lifecycle? =
      if (postStart == null && preStop == null) null
      else
          LifecycleBuilder()
              .withPostStart(postStart?.let(::execHandler))
              .withPreStop(preStop?.let(::execHandler))
              .build()

  private fun execHandler(command: List<String>) =
      LifecycleHandlerBuilder().withExec(ExecActionBuilder().withCommand(command).build()).build()

  private fun mainPort(): Int =
      checkNotNull(ports.firstOrNull()) { "Container '$name' has no port for its probes" }.number
}
