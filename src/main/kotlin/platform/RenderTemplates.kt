package platform

import dsl.config.ConfigMapRef
import dsl.pod.ContainerScope
import dsl.pod.EmptyDirVolume
import dsl.pod.EnvScope
import dsl.pod.Memory
import dsl.pod.Mi
import dsl.pod.MountsScope
import dsl.pod.PodScope
import dsl.pod.emptyDir
import dsl.sealedsecrets.SealedKey
import versions.Images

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

context(mounts: MountsScope)
infix fun RenderedFile.at(path: String) =
    mounts.Mount(volume, at = path, readOnly = true, subPath = fileName)

fun templateVar(variable: String) = "\${$variable}"

fun templateVar(key: SealedKey) = templateVar(key.key)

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
      InitContainer("render-config", Images.NGINX) { Memory(typical = 32.Mi, max = 256.Mi) }
      Renderer(initContainers.last())
    } as Renderer
