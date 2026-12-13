package dsl.pod

import dsl.AppScope
import dsl.K8sDsl
import dsl.WorkloadDefaults
import dsl.toDnsLabel
import kotlin.time.Duration
import org.cdk8s.plus33.k8s.ObjectMeta
import org.cdk8s.plus33.k8s.PodSecurityContext
import org.cdk8s.plus33.k8s.PodSpec
import org.cdk8s.plus33.k8s.PodTemplateSpec
import org.cdk8s.plus33.k8s.Toleration

@K8sDsl
open class PodScope
internal constructor(
    internal val app: AppScope,
    internal val defaults: WorkloadDefaults,
    private val defaultContainerName: String,
) {
  internal val workloadName
    get() = defaults.name

  internal val containers = mutableListOf<ContainerScope>()
  internal val initContainers = mutableListOf<ContainerScope>()

  /** State that extensions keep per pod (e.g. a shared helper container). */
  internal val extensions = mutableMapOf<Any, Any>()

  var hostPID: Boolean? = null
  private var hostNetwork: Boolean? = null
  private var dnsPolicy: String? = null
  private var tolerations: List<Toleration>? = null
  internal var serviceAccount: String? = null
  private var terminationGracePeriod: Duration? = null
  private var runAsUser: Int? = null
  private var runAsGroup: Int? = null
  private var fsGroup: Int? = null
  private var supplementalGroups: List<Int>? = null

  /**
   * Shares the node's network namespace. [clusterDns] keeps resolving cluster services, which host
   * networking otherwise loses.
   */
  fun HostNetwork(clusterDns: Boolean = false) {
    hostNetwork = true
    if (clusterDns) dnsPolicy = "ClusterFirstWithHostNet"
  }

  /** Also schedules on nodes tainted NoSchedule, e.g. the control plane. */
  fun TolerateNoSchedule() {
    tolerations = listOf(Toleration.builder().operator("Exists").effect("NoSchedule").build())
  }

  fun RunAs(user: Int, group: Int) {
    runAsUser = user
    runAsGroup = group
  }

  /** How long the pod's containers may take to stop before they are killed. */
  fun TerminationGracePeriod(period: Duration) {
    terminationGracePeriod = period
  }

  fun FsGroup(group: Int) {
    fsGroup = group
  }

  fun SupplementalGroups(vararg groups: Int) {
    supplementalGroups = groups.toList()
  }

  /** Container named after its workload; enough for the usual single-container pod. */
  fun Container(image: String, content: ContainerScope.() -> Unit = {}) =
      Container(defaultContainerName, image, content)

  fun Container(name: String, image: String, content: ContainerScope.() -> Unit = {}) {
    check(containers.none { it.name == name }) { "Duplicate container name '$name'" }
    containers += ContainerScope(app, this, name, image).apply(content)
  }

  fun InitContainer(name: String, image: String, content: ContainerScope.() -> Unit = {}) {
    initContainers += ContainerScope(app, this, name, image).apply(content)
  }

  internal fun buildSpec(restartPolicy: String? = null): PodSpec {
    val volumeNames = resolveVolumeNames()
    return PodSpec.builder()
        .containers(containers.map { it.build(volumeNames::getValue) })
        .initContainers(initContainers.map { it.build(volumeNames::getValue) }.ifEmpty { null })
        .volumes(volumeNames.map { (volume, name) -> volume.build(name) }.ifEmpty { null })
        .restartPolicy(restartPolicy)
        .securityContext(buildSecurityContext())
        .hostNetwork(hostNetwork)
        .hostPid(hostPID)
        .dnsPolicy(dnsPolicy)
        .tolerations(tolerations)
        .serviceAccountName(serviceAccount)
        .terminationGracePeriodSeconds(terminationGracePeriod?.inWholeSeconds)
        .enableServiceLinks(defaults.enableServiceLinks)
        .build()
  }

  internal fun buildTemplate(
      labels: Map<String, String>,
      restartPolicy: String? = null,
  ): PodTemplateSpec {
    val podLabels = labels + defaults.podLabels
    val annotations = defaults.podAnnotations.toMap()
    return PodTemplateSpec.builder()
        .metadata(
            if (podLabels.isEmpty() && annotations.isEmpty()) null
            else
                ObjectMeta.builder()
                    .labels(podLabels.ifEmpty { null })
                    .annotations(annotations.ifEmpty { null })
                    .build()
        )
        .spec(buildSpec(restartPolicy))
        .build()
  }

  private fun buildSecurityContext(): PodSecurityContext? =
      if (listOf(runAsUser, runAsGroup, fsGroup, supplementalGroups).all { it == null }) null
      else
          PodSecurityContext.builder()
              .runAsUser(runAsUser)
              .runAsGroup(runAsGroup)
              .fsGroup(fsGroup)
              .supplementalGroups(supplementalGroups)
              .build()

  /** Volumes come from the mounts; unnamed ones take the last segment of their first mount path. */
  private fun resolveVolumeNames(): Map<Volume, String> {
    val names = linkedMapOf<Volume, String>()
    (containers + initContainers)
        .flatMap { it.mounts }
        .forEach { mount ->
          names.getOrPut(mount.volume) { mount.volume.name ?: nameAfterMountPath(mount.path) }
        }
    names.values
        .groupingBy { it }
        .eachCount()
        .filterValues { it > 1 }
        .keys
        .forEach { error("Several volumes resolve to the name '$it': name them explicitly") }
    return names
  }

  private fun nameAfterMountPath(path: String) =
      toDnsLabel(path.trimEnd('/').substringAfterLast('/'))
}
