package dsl.pod

import dsl.AppScope
import dsl.K8sDsl
import dsl.WorkloadDefaults
import dsl.objectMeta
import dsl.toDnsLabel
import io.fabric8.kubernetes.api.model.PodDNSConfig
import io.fabric8.kubernetes.api.model.PodDNSConfigBuilder
import io.fabric8.kubernetes.api.model.PodSecurityContext
import io.fabric8.kubernetes.api.model.PodSecurityContextBuilder
import io.fabric8.kubernetes.api.model.PodSpec
import io.fabric8.kubernetes.api.model.PodSpecBuilder
import io.fabric8.kubernetes.api.model.PodTemplateSpec
import io.fabric8.kubernetes.api.model.PodTemplateSpecBuilder
import io.fabric8.kubernetes.api.model.SeccompProfileBuilder
import io.fabric8.kubernetes.api.model.Toleration
import io.fabric8.kubernetes.api.model.TolerationBuilder
import kotlin.time.Duration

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
  private var dnsConfig: PodDNSConfig? = null
  private var tolerations: List<Toleration>? = null
  internal var serviceAccount: String? = null
  private var terminationGracePeriod: Duration? = null
  private var runAsUser: Long? = defaults.user?.toLong()
  private var runAsGroup: Long? = defaults.user?.toLong()
  private var fsGroup: Long? = null
  private var supplementalGroups: List<Long>? = null

  /**
   * Shares the node's network namespace. [clusterDns] keeps resolving cluster services, which host
   * networking otherwise loses.
   */
  fun HostNetwork(clusterDns: Boolean = false) {
    hostNetwork = true
    if (clusterDns) dnsPolicy = "ClusterFirstWithHostNet"
  }

  /**
   * Resolver options of the pod. Kubernetes defaults to `ndots:5`, so a pod whose resolver cannot
   * answer the cluster search domains waits out their timeouts before every external lookup.
   */
  fun DnsOptions(ndots: Int) {
    dnsConfig =
        PodDNSConfigBuilder()
            .addNewOption()
            .withName("ndots")
            .withValue(ndots.toString())
            .endOption()
            .build()
  }

  /** Also schedules on nodes tainted NoSchedule, e.g. the control plane. */
  fun TolerateNoSchedule() {
    tolerations =
        listOf(TolerationBuilder().withOperator("Exists").withEffect("NoSchedule").build())
  }

  fun RunAs(user: Int, group: Int) {
    runAsUser = user.toLong()
    runAsGroup = group.toLong()
  }

  /** For images that only work as root, whatever the user of the app. */
  fun RunAsRoot(because: String) {
    require(because.isNotBlank())
    RunAs(user = 0, group = 0)
  }

  /** How long the pod's containers may take to stop before they are killed. */
  fun TerminationGracePeriod(period: Duration) {
    terminationGracePeriod = period
  }

  fun FsGroup(group: Int) {
    fsGroup = group.toLong()
  }

  fun SupplementalGroups(vararg groups: Int) {
    supplementalGroups = groups.map { it.toLong() }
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
    return PodSpecBuilder()
        .withContainers(containers.map { it.build(volumeNames::getValue) })
        .withInitContainers(initContainers.map { it.build(volumeNames::getValue) })
        .withVolumes(volumeNames.map { (volume, name) -> volume.build(name) })
        .withRestartPolicy(restartPolicy)
        .withSecurityContext(buildSecurityContext())
        .withHostNetwork(hostNetwork)
        .withHostPID(hostPID)
        .withDnsPolicy(dnsPolicy)
        .withDnsConfig(dnsConfig)
        .withTolerations(tolerations)
        .withServiceAccountName(serviceAccount)
        .withAutomountServiceAccountToken(
            if (defaults.restricted && serviceAccount == null) false else null
        )
        .withTerminationGracePeriodSeconds(terminationGracePeriod?.inWholeSeconds)
        .withEnableServiceLinks(defaults.enableServiceLinks)
        .build()
  }

  internal fun buildTemplate(
      labels: Map<String, String>,
      restartPolicy: String? = null,
  ): PodTemplateSpec {
    val podLabels = labels + defaults.podLabels
    val annotations = defaults.podAnnotations.toMap()
    return PodTemplateSpecBuilder()
        .withMetadata(
            if (podLabels.isEmpty() && annotations.isEmpty()) null
            else objectMeta(labels = podLabels, annotations = annotations)
        )
        .withSpec(buildSpec(restartPolicy))
        .build()
  }

  private fun buildSecurityContext(): PodSecurityContext? =
      if (
          !defaults.restricted &&
              listOf(runAsUser, runAsGroup, fsGroup, supplementalGroups).all { it == null }
      )
          null
      else
          PodSecurityContextBuilder()
              .withRunAsUser(runAsUser)
              .withRunAsGroup(runAsGroup)
              .withFsGroup(fsGroup)
              .withSupplementalGroups(supplementalGroups)
              .withRunAsNonRoot(if (defaults.restricted && runAsUser != 0L) true else null)
              .withSeccompProfile(
                  if (defaults.restricted)
                      SeccompProfileBuilder().withType("RuntimeDefault").build()
                  else null
              )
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
