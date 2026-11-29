package dsl

import imports.k8s.Container
import imports.k8s.ContainerPort
import imports.k8s.Probe

data class NamedPort(val name: String, val number: Int)

@K8sDsl
class ContainerScope internal constructor(internal val name: String, private val image: String) {
  var imagePullPolicy = "IfNotPresent"
  var args: List<String>? = null

  internal val ports = mutableListOf<NamedPort>()
  private var readiness: Probe? = null
  private var liveness: Probe? = null
  private var startup: Probe? = null

  fun Port(name: String, number: Int) {
    ports += NamedPort(name, number)
  }

  fun Readiness(action: ProbeAction) {
    readiness = readinessProbe(action)
  }

  fun Liveness(action: ProbeAction) {
    liveness = livenessProbe(action)
  }

  fun Startup(action: ProbeAction) {
    startup = startupProbe(action)
  }

  /** Stateless services: readiness + liveness. */
  fun StandardProbes(action: ProbeAction) {
    Readiness(action)
    Liveness(action)
  }

  /** Slow-starting apps: readiness + liveness + startup. */
  fun ProbesWithStartup(action: ProbeAction) {
    Readiness(action)
    Liveness(action)
    Startup(action)
  }

  /** Databases/stateful: readiness + startup, no liveness. */
  fun StatefulProbes(action: ProbeAction) {
    Readiness(action)
    Startup(action)
  }

  internal fun build(): Container =
      Container.builder()
          .name(name)
          .image(image)
          .imagePullPolicy(imagePullPolicy)
          .args(args)
          .ports(
              ports
                  .map { ContainerPort.builder().name(it.name).containerPort(it.number).build() }
                  .ifEmpty { null }
          )
          .readinessProbe(readiness)
          .livenessProbe(liveness)
          .startupProbe(startup)
          .build()
}
