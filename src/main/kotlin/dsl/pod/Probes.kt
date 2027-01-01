package dsl.pod

import io.fabric8.kubernetes.api.model.ExecActionBuilder
import io.fabric8.kubernetes.api.model.HTTPGetActionBuilder
import io.fabric8.kubernetes.api.model.IntOrString
import io.fabric8.kubernetes.api.model.Probe
import io.fabric8.kubernetes.api.model.ProbeBuilder
import io.fabric8.kubernetes.api.model.TCPSocketActionBuilder
import kotlin.time.Duration

fun interface ProbeAction {
  fun applyTo(probe: ProbeBuilder, mainPort: () -> Int): ProbeBuilder
}

fun tcp(port: Int? = null) = ProbeAction { probe, mainPort ->
  probe.withTcpSocket(TCPSocketActionBuilder().withPort(IntOrString(port ?: mainPort())).build())
}

fun http(path: String, port: Int? = null, host: String? = null) = ProbeAction { probe, mainPort ->
  probe.withHttpGet(
      HTTPGetActionBuilder()
          .withPath(path)
          .withPort(IntOrString(port ?: mainPort()))
          .apply { host?.let { addNewHttpHeader("Host", it) } }
          .withScheme("HTTP")
          .build()
  )
}

fun exec(vararg command: String) = ProbeAction { probe, _ ->
  probe.withExec(ExecActionBuilder().withCommand(command.toList()).build())
}

data class ProbeTiming(
    val initialDelay: Duration? = null,
    val period: Duration? = null,
    val timeout: Duration? = null,
    val failureThreshold: Int? = null,
)

internal class ContainerProbe(private val action: ProbeAction, private val timing: ProbeTiming) {
  fun build(mainPort: () -> Int): Probe =
      action
          .applyTo(ProbeBuilder(), mainPort)
          .withInitialDelaySeconds(timing.initialDelay?.inWholeSeconds?.toInt())
          .withPeriodSeconds(timing.period?.inWholeSeconds?.toInt())
          .withTimeoutSeconds(timing.timeout?.inWholeSeconds?.toInt())
          .withFailureThreshold(timing.failureThreshold)
          .build()
}

internal class ContainerProbes {
  var readiness: ContainerProbe? = null
  var liveness: ContainerProbe? = null
  var startup: ContainerProbe? = null
}

fun ContainerScope.Readiness(action: ProbeAction, timing: ProbeTiming = ProbeTiming()) {
  probes.readiness = ContainerProbe(action, timing)
}

fun ContainerScope.Liveness(action: ProbeAction, timing: ProbeTiming = ProbeTiming()) {
  probes.liveness = ContainerProbe(action, timing)
}

fun ContainerScope.Startup(action: ProbeAction, timing: ProbeTiming = ProbeTiming()) {
  probes.startup = ContainerProbe(action, timing)
}
