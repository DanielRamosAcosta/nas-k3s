package dsl

import org.cdk8s.App
import org.cdk8s.Chart
import org.cdk8s.ChartProps

@K8sDsl
class RootScope
internal constructor(internal val app: App, internal val policies: List<WorkloadPolicy>)

@K8sDsl
class AppScope
internal constructor(
    internal val root: RootScope,
    internal val chart: Chart,
    internal val name: String,
    internal val namespace: String,
) {
  /** Classpath directory with the app's files: `<namespace>/<app>`. */
  internal val resourceDir = "$namespace/$name"

  private val declared = mutableMapOf<Any, Any>()

  /** Objects declared once per app even when several pieces ask for them. */
  @Suppress("UNCHECKED_CAST")
  internal fun <T : Any> once(key: Any, declare: () -> T): T = declared.getOrPut(key, declare) as T
}

/** Synthesizes every [App] declared in [content], applying [policies] to all their workloads. */
fun render(policies: List<WorkloadPolicy> = emptyList(), content: RootScope.() -> Unit) {
  val app = App()
  RootScope(app, policies).content()
  app.synth()
}

/** A chart: its own namespace, and [labels] on every object it contains. */
context(root: RootScope)
fun <T> App(
    name: String,
    namespace: String,
    labels: Map<String, String> = emptyMap(),
    content: AppScope.() -> T,
): T {
  val props = ChartProps.builder().namespace(namespace).labels(labels).build()
  return AppScope(root, Chart(root.app, name, props), name, namespace).content()
}
