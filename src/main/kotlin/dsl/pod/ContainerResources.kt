package dsl.pod

import io.fabric8.kubernetes.api.model.Quantity
import io.fabric8.kubernetes.api.model.ResourceRequirements
import io.fabric8.kubernetes.api.model.ResourceRequirementsBuilder

internal class ContainerResources {
  val requests = mutableMapOf<String, Quantity>()
  val limits = mutableMapOf<String, Quantity>()

  fun build(): ResourceRequirements? =
      if (requests.isEmpty() && limits.isEmpty()) null
      else ResourceRequirementsBuilder().addToRequests(requests).addToLimits(limits).build()
}

fun ContainerScope.Requests(cpu: Quantity? = null, memory: Quantity? = null) {
  cpu?.let { resources.requests["cpu"] = it }
  memory?.let { resources.requests["memory"] = it }
}

fun ContainerScope.Limits(cpu: Quantity? = null, memory: Quantity? = null) {
  cpu?.let { resources.limits["cpu"] = it }
  memory?.let { resources.limits["memory"] = it }
}

fun ContainerScope.Limit(resource: String, quantity: Any) {
  resources.limits[resource] = Quantity(quantity.toString())
}

/** Without a request, Kubernetes reserves the whole limit. */
fun ContainerScope.Memory(typical: Quantity, max: Quantity) {
  Requests(memory = typical)
  Limits(memory = max)
}
