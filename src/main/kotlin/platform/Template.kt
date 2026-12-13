package platform

import dsl.config.ConfigMap
import dsl.config.ConfigMapRef
import dsl.pod.ContainerScope
import dsl.pod.EmptyDirVolume
import dsl.pod.EnvScope
import dsl.pod.MountsScope
import dsl.pod.PodScope
import dsl.pod.emptyDir
import dsl.sealedsecrets.SealedKey

private const val ENVSUBST_IMAGE = "docker.io/bhgedigital/envsubst:v1.0-alpine3.6"

/**
 * [template] from the app's resources with `${VAR}` placeholders filled from [env], mounted
 * read-only as the file [at]. An init container renders it, so the secrets never land in a
 * ConfigMap.
 */
fun MountsScope.Template(template: String, at: String, env: EnvScope.() -> Unit = {}) =
    mountTemplate(with(container.app) { ConfigMap(template) }, at, env)

/** Like [Template], for a generated template (e.g. a serialized config with [templateVar]s). */
fun MountsScope.Template(
    template: String,
    at: String,
    content: String,
    env: EnvScope.() -> Unit = {},
) = mountTemplate(with(container.app) { ConfigMap(template) { content } }, at, env)

/** A placeholder the `render-config` init container fills from the template's env [variable]. */
fun templateVar(variable: String) = "\${$variable}"

/** The placeholder of a sealed [key], which the template's env gets from its SealedSecret. */
fun templateVar(key: SealedKey) = templateVar(key.key)

private fun MountsScope.mountTemplate(
    configMap: ConfigMapRef,
    at: String,
    env: EnvScope.() -> Unit,
) {
  val rendered = container.pod.renderer().add(configMap, env)
  SubPath(rendered, configMap.fileName, at, readOnly = true)
}

/** The pod's single `render-config` init container, rendering every template of the pod. */
private class Renderer(private val container: ContainerScope) {
  val output: EmptyDirVolume = emptyDir("rendered")
  private val templates = mutableListOf<String>()

  fun add(template: ConfigMapRef, env: EnvScope.() -> Unit): EmptyDirVolume {
    templates += template.fileName
    container.Command(
        "sh",
        "-c",
        templates.joinToString(" && ") { "envsubst < /templates/$it > /output/$it" },
    )
    container.Env(env)
    val output = output
    container.mounts.removeIf { it.volume === output }
    container.Mounts {
      File(template, "/templates")
      Volume(output, at = "/output")
    }
    return output
  }
}

private fun PodScope.renderer(): Renderer =
    extensions.getOrPut(Renderer::class) {
      InitContainer("render-config", ENVSUBST_IMAGE)
      Renderer(initContainers.last())
    } as Renderer
