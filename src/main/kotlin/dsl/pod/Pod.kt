package dsl.pod

import dsl.AppScope
import dsl.K8sDsl
import dsl.config.ConfigMapRef
import dsl.toDnsLabel
import imports.k8s.ObjectMeta
import imports.k8s.PodSecurityContext
import imports.k8s.PodSpec
import imports.k8s.PodTemplateSpec

private const val RENDERER = "render-config"
private const val ENVSUBST_IMAGE = "docker.io/bhgedigital/envsubst:v1.0-alpine3.6"

@K8sDsl
open class PodScope
internal constructor(
    private val app: AppScope,
    private val workload: String,
    private val defaultName: String,
) {
  internal val containers = mutableListOf<ContainerScope>()
  private val initContainers = mutableListOf<ContainerScope>()
  private var runAsUser: Int? = null
  private var runAsGroup: Int? = null
  private var fsGroup: Int? = null
  private var supplementalGroups: List<Int>? = null

  fun RunAs(user: Int, group: Int) {
    runAsUser = user
    runAsGroup = group
  }

  fun FsGroup(group: Int) {
    fsGroup = group
  }

  fun SupplementalGroups(vararg groups: Int) {
    supplementalGroups = groups.toList()
  }

  fun Container(image: String, content: ContainerScope.() -> Unit = {}) =
      Container(defaultName, image, content)

  fun Container(name: String, image: String, content: ContainerScope.() -> Unit = {}) {
    check(containers.none { it.name == name }) { "Duplicate container name '$name'" }
    containers += ContainerScope(app, this, workload, name, image).apply(content)
  }

  fun InitContainer(name: String, image: String, content: ContainerScope.() -> Unit = {}) {
    initContainers += ContainerScope(app, this, workload, name, image).apply(content)
  }

  private val renderedFiles = emptyDir("rendered")
  private val templates = mutableListOf<String>()

  /** Adds [template] to the pod's single `render-config` init container (envsubst). */
  internal fun render(template: ConfigMapRef, env: EnvScope.() -> Unit): Volume {
    val renderer =
        initContainers.find { it.name == RENDERER }
            ?: ContainerScope(app, this, workload, RENDERER, ENVSUBST_IMAGE).also {
              initContainers += it
            }
    templates += template.fileName
    renderer.Command(
        "sh",
        "-c",
        templates.joinToString(" && ") { "envsubst < /templates/$it > /output/$it" },
    )
    renderer.Env(env)
    val output = renderedFiles
    renderer.mounts.removeIf { it.volume === output }
    renderer.Mounts {
      File(template, "/templates")
      Volume(output, at = "/output")
    }
    return output
  }

  internal fun buildSpec(restartPolicy: String? = null): PodSpec {
    val volumeNames = resolveVolumeNames()
    return PodSpec.builder()
        .containers(containers.map { it.build(volumeNames::getValue) })
        .initContainers(initContainers.map { it.build(volumeNames::getValue) }.ifEmpty { null })
        .volumes(volumeNames.map { (volume, name) -> volume.build(name) }.ifEmpty { null })
        .restartPolicy(restartPolicy)
        .securityContext(buildSecurityContext())
        // Pods reach services through DNS; the legacy <SVC>_PORT=tcp://… variables only collide
        // with apps reading their settings from <APP>_* variables.
        .enableServiceLinks(false)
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

  internal fun buildTemplate(
      labels: Map<String, String>? = null,
      annotations: Map<String, String>? = null,
      restartPolicy: String? = null,
  ): PodTemplateSpec =
      PodTemplateSpec.builder()
          .metadata(
              if (labels == null && annotations == null) null
              else ObjectMeta.builder().labels(labels).annotations(annotations).build()
          )
          .spec(buildSpec(restartPolicy))
          .build()
}
