package dsl

import dsl.config.ConfigMapRef
import dsl.config.SealedSecretRef
import org.cdk8s.App
import org.cdk8s.Chart
import org.cdk8s.ChartProps

@K8sDsl class RootScope internal constructor(internal val app: App)

@K8sDsl
class AppScope
internal constructor(
    internal val chart: Chart,
    internal val name: String,
    internal val namespace: Namespace,
) {
  internal val resourceDir = "${namespace.value}/$name"

  internal val configMaps = mutableMapOf<String, ConfigMapRef>()
  internal val sealedSecrets = mutableMapOf<String, Pair<Map<String, String>, SealedSecretRef>>()
}

fun render(content: RootScope.() -> Unit) {
  val app = App()
  RootScope(app).content()
  app.synth()
}

context(root: RootScope)
fun <T> App(name: String, namespace: Namespace, content: AppScope.() -> T): T {
  val props = ChartProps.builder().namespace(namespace.value).labels(mapOf("app" to name)).build()
  return AppScope(Chart(root.app, name, props), name, namespace).content()
}
