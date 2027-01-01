package dsl.networking

import dsl.AppScope
import dsl.K8sDsl

@K8sDsl
class ForeignPodsScope internal constructor() {
  internal val destinations = mutableListOf<Destination>()
  internal val publicPorts = mutableListOf<Int>()
  internal var usesApiServer = false

  fun Reaches(vararg targets: Reachable) {
    destinations += targets.map { it.destination }
  }

  fun ReachableFromAnywhere(port: Int) {
    publicPorts += port
  }

  fun UsesApiServer() {
    usesApiServer = true
  }
}

/** The connections of pods that k3s deploys by itself. */
context(scope: AppScope)
fun ForeignPods(name: String, selector: PodSelector, content: ForeignPodsScope.() -> Unit) {
  val pods = ForeignPodsScope().apply(content)
  scope.pods +=
      NetworkedPod(
          name,
          selector,
          pods.destinations,
          pods.usesApiServer,
          scrapedPorts = emptyList(),
          publicPorts = pods.publicPorts,
      )
}
