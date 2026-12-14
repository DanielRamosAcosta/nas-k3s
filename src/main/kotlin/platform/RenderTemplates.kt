package platform

import dsl.config.ConfigMapRef
import dsl.pod.ContainerScope
import dsl.pod.EmptyDirVolume
import dsl.pod.EnvScope
import dsl.pod.MountsScope
import dsl.pod.PodScope
import dsl.pod.emptyDir
import dsl.sealedsecrets.SealedKey
import versions.Images

/**
 * Renders [templates], ConfigMaps with `${VAR}` placeholders, filling them from [env] in the pod's
 * `render-config` init container, so the secrets never land in a ConfigMap. Mount each rendered
 * file through the result.
 */
fun PodScope.RenderTemplates(
    vararg templates: ConfigMapRef,
    env: EnvScope.() -> Unit = {},
): RenderedTemplates {
  val renderer = renderer()
  templates.forEach { renderer.add(it) }
  renderer.container.Env(env)
  return RenderedTemplates(renderer.output, templates.toList())
}

class RenderedTemplates
internal constructor(
    private val output: EmptyDirVolume,
    private val templates: List<ConfigMapRef>,
) {
  operator fun get(template: ConfigMapRef): RenderedFile {
    require(template in templates) { "Template '${template.fileName}' is not rendered here" }
    return RenderedFile(output, template.fileName)
  }
}

class RenderedFile
internal constructor(internal val volume: EmptyDirVolume, internal val fileName: String)

/** The rendered file, read-only, as the file [path]. */
context(mounts: MountsScope)
infix fun RenderedFile.at(path: String) =
    mounts.Mount(volume, at = path, readOnly = true, subPath = fileName)

/** A placeholder the `render-config` init container fills from the template's env [variable]. */
fun templateVar(variable: String) = "\${$variable}"

/** The placeholder of a sealed [key], which the template's env gets from its SealedSecret. */
fun templateVar(key: SealedKey) = templateVar(key.key)

/** The pod's single `render-config` init container, rendering every template of the pod. */
private class Renderer(val container: ContainerScope) {
  val output: EmptyDirVolume = emptyDir("rendered")
  private val templates = mutableListOf<String>()

  fun add(template: ConfigMapRef) {
    templates += template.fileName
    container.Command(
        "sh",
        "-c",
        templates.joinToString(" && ") { "envsubst < /templates/$it > /output/$it" },
    )
    val output = output
    container.mounts.removeIf { it.volume === output }
    container.Mounts {
      template at "/templates"
      output at "/output"
    }
  }
}

private fun PodScope.renderer(): Renderer =
    extensions.getOrPut(Renderer::class) {
      InitContainer("render-config", Images.ENVSUBST)
      Renderer(initContainers.last())
    } as Renderer
