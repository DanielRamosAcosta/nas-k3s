package dsl.pod

import dsl.AppScope
import dsl.K8sDsl
import org.cdk8s.plus33.k8s.Capabilities
import org.cdk8s.plus33.k8s.Container
import org.cdk8s.plus33.k8s.ContainerPort
import org.cdk8s.plus33.k8s.EnvVar
import org.cdk8s.plus33.k8s.ExecAction
import org.cdk8s.plus33.k8s.Lifecycle
import org.cdk8s.plus33.k8s.LifecycleHandler
import org.cdk8s.plus33.k8s.Probe
import org.cdk8s.plus33.k8s.Quantity
import org.cdk8s.plus33.k8s.ResourceRequirements
import org.cdk8s.plus33.k8s.SeccompProfile
import org.cdk8s.plus33.k8s.SecurityContext
import org.cdk8s.plus33.k8s.VolumeMount

data class NamedPort(val name: String, val number: Int, val udp: Boolean = false)

@K8sDsl
class ContainerScope
internal constructor(
    internal val app: AppScope,
    internal val pod: PodScope,
    internal val name: String,
    private val image: String,
) {
  var imagePullPolicy: String? = null

  internal val ports = mutableListOf<NamedPort>()
  internal val env = mutableListOf<EnvVar>()
  internal val mounts = mutableListOf<MountPoint>()

  /** Annotations this container asks its Service to carry (e.g. a scraping integration's). */
  internal val serviceAnnotations = mutableMapOf<String, String>()

  private var command: List<String>? = null
  private var args: List<String>? = null
  private var allowPrivilegeEscalation: Boolean? = null
  private var keptCapabilities: List<String>? = null
  private var runtimeDefaultSeccomp = false
  private var privileged: Boolean? = null
  private var readOnlyRootFilesystem: Boolean? = null
  private var nonRoot: Boolean? = null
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

  fun Requests(cpu: String? = null, memory: String? = null) {
    cpu?.let { requests["cpu"] = Quantity.fromString(it) }
    memory?.let { requests["memory"] = Quantity.fromString(it) }
  }

  fun Limits(cpu: String? = null, memory: String? = null) {
    cpu?.let { limits["cpu"] = Quantity.fromString(it) }
    memory?.let { limits["memory"] = Quantity.fromString(it) }
  }

  /** Limit on any resource, extended ones included (devices exposed by a device plugin…). */
  fun Limit(resource: String, quantity: Any) {
    limits[resource] = Quantity.fromString(quantity.toString())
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

  fun Privileged() {
    privileged = true
  }

  fun ReadOnlyRootFilesystem() {
    readOnlyRootFilesystem = true
  }

  /** Refuses to start if the image would run as root. */
  fun NonRoot() {
    nonRoot = true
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
      Container.builder()
          .name(name)
          .image(image)
          .imagePullPolicy(imagePullPolicy ?: pod.defaults.imagePullPolicy)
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
          .securityContext(buildSecurityContext())
          .lifecycle(buildLifecycle())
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
          SecurityContext.builder()
              .allowPrivilegeEscalation(allowPrivilegeEscalation)
              .capabilities(
                  keptCapabilities?.let {
                    Capabilities.builder().drop(listOf("ALL")).add(it.ifEmpty { null }).build()
                  }
              )
              .seccompProfile(
                  if (runtimeDefaultSeccomp) SeccompProfile.builder().type("RuntimeDefault").build()
                  else null
              )
              .privileged(privileged)
              .readOnlyRootFilesystem(readOnlyRootFilesystem)
              .runAsNonRoot(nonRoot)
              .build()

  private fun buildLifecycle(): Lifecycle? =
      if (postStart == null && preStop == null) null
      else
          Lifecycle.builder()
              .postStart(postStart?.let(::execHandler))
              .preStop(preStop?.let(::execHandler))
              .build()

  private fun execHandler(command: List<String>) =
      LifecycleHandler.builder().exec(ExecAction.builder().command(command).build()).build()

  private fun mainPort(): Int =
      checkNotNull(ports.firstOrNull()) { "Container '$name' has no port for its probes" }.number
}
