package dsl.pod

import dsl.AppScope
import dsl.K8sDsl
import dsl.WorkloadDefaults
import dsl.networking.NetworkedPod
import dsl.networking.PodNetwork
import dsl.networking.PodSelector
import dsl.objectMeta
import dsl.prometheus.scrapedPort
import io.fabric8.kubernetes.api.model.PodDNSConfig
import io.fabric8.kubernetes.api.model.PodDNSConfigBuilder
import io.fabric8.kubernetes.api.model.PodSpec
import io.fabric8.kubernetes.api.model.PodSpecBuilder
import io.fabric8.kubernetes.api.model.PodTemplateSpec
import io.fabric8.kubernetes.api.model.PodTemplateSpecBuilder
import io.fabric8.kubernetes.api.model.Toleration
import io.fabric8.kubernetes.api.model.TolerationBuilder
import kotlin.time.Duration

@K8sDsl
open class PodScope
internal constructor(
    internal val app: AppScope,
    internal val defaults: WorkloadDefaults,
    private val defaultContainerName: String,
) : PodNetwork() {
  internal val workloadName
    get() = defaults.name

  internal val containers = mutableListOf<ContainerScope>()
  internal val initContainers = mutableListOf<ContainerScope>()

  internal val extensions = mutableMapOf<Any, Any>()

  var hostPID: Boolean? = null
  private var hostNetwork: Boolean? = null
  private var hostUsers: Boolean? = if (defaults.ownUserNamespace) false else null
  private var dnsPolicy: String? = null
  private var dnsConfig: PodDNSConfig? = null
  private var tolerations: List<Toleration>? = null
  internal var serviceAccount: String? = null
  private var terminationGracePeriod: Duration? = null

  internal val security = PodSecurity(defaults.user, defaults.restricted)

  fun HostNetwork(clusterDns: Boolean = false) {
    hostNetwork = true
    if (clusterDns) dnsPolicy = "ClusterFirstWithHostNet"
  }

  fun HostUsers() {
    hostUsers = true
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

  fun TerminationGracePeriod(period: Duration) {
    terminationGracePeriod = period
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
    val volumeNames = volumeNames(containers + initContainers)
    return PodSpecBuilder()
        .withContainers(containers.map { it.build(volumeNames::getValue) })
        .withInitContainers(initContainers.map { it.build(volumeNames::getValue) })
        .withVolumes(volumeNames.map { (volume, name) -> volume.build(name) })
        .withRestartPolicy(restartPolicy)
        .withSecurityContext(security.build())
        .withHostNetwork(hostNetwork)
        .withHostPID(hostPID)
        .withHostUsers(hostUsers.takeUnless { hostNetwork == true || hostPID == true })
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
          network = this,
          (containers.map { it.serviceAnnotations } + defaults.podAnnotations)
              .mapNotNull(::scrapedPort)
              .distinct(),
          hostNetwork == true,
      )
}
