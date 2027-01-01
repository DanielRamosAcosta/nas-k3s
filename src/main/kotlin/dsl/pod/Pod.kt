package dsl.pod

import dsl.AppScope
import dsl.K8sDsl
import dsl.WorkloadDefaults
import dsl.networking.Destination
import dsl.networking.NetworkedPod
import dsl.networking.PodSelector
import dsl.objectMeta
import dsl.prometheus.SCRAPE_PORT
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

  internal val destinations = mutableListOf<Destination>()
  internal var usesApiServer = false
  internal val publicPorts = mutableListOf<Int>()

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

  fun HostNetwork(clusterDns: Boolean = false) {
    hostNetwork = true
    if (clusterDns) dnsPolicy = "ClusterFirstWithHostNet"
  }

  fun DnsOptions(ndots: Int) {
    dnsConfig =
        PodDNSConfigBuilder()
            .addNewOption()
            .withName("ndots")
            .withValue(ndots.toString())
            .endOption()
            .build()
  }

  fun TolerateNoSchedule() {
    tolerations =
        listOf(TolerationBuilder().withOperator("Exists").withEffect("NoSchedule").build())
  }

  fun RunAs(user: Int, group: Int) {
    runAsUser = user.toLong()
    runAsGroup = group.toLong()
  }

  fun RunAsRoot() {
    RunAs(user = 0, group = 0)
  }

  fun TerminationGracePeriod(period: Duration) {
    terminationGracePeriod = period
  }

  fun FsGroup(group: Int) {
    fsGroup = group.toLong()
  }

  fun SupplementalGroups(vararg groups: Int) {
    supplementalGroups = groups.map { it.toLong() }
  }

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

  internal fun networked() =
      NetworkedPod(
          defaults.name,
          PodSelector(app.namespace, defaults.selector),
          destinations,
          usesApiServer,
          (containers.map { it.serviceAnnotations } + defaults.podAnnotations)
              .mapNotNull { it[SCRAPE_PORT]?.toInt() }
              .distinct(),
          hostNetwork == true,
          publicPorts,
      )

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
