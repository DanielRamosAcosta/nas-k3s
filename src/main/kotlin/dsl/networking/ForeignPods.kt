package dsl.networking

import dsl.AppScope

/** The connections of pods that k3s deploys by itself. */
context(scope: AppScope)
fun ForeignPods(name: String, selector: PodSelector, content: PodNetwork.() -> Unit) {
  scope.pods +=
      NetworkedPod(name, selector, PodNetwork().apply(content), scrapedPorts = emptyList())
}
