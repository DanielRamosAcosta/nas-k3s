package dsl.pod

import io.fabric8.kubernetes.api.model.ExecActionBuilder
import io.fabric8.kubernetes.api.model.HTTPGetActionBuilder
import io.fabric8.kubernetes.api.model.HTTPHeaderBuilder
import io.fabric8.kubernetes.api.model.IntOrString
import io.fabric8.kubernetes.api.model.Probe
import io.fabric8.kubernetes.api.model.ProbeBuilder
import io.fabric8.kubernetes.api.model.TCPSocketActionBuilder
import kotlin.time.Duration

/** What a probe checks. Without an explicit port it targets the container's main (first) port. */
fun interface ProbeAction {
  fun applyTo(probe: ProbeBuilder, mainPort: () -> Int): ProbeBuilder
}

fun tcp(port: Int? = null) = ProbeAction { probe, mainPort ->
  probe.withTcpSocket(TCPSocketActionBuilder().withPort(IntOrString(port ?: mainPort())).build())
}

/**
 * [host]: `Host` header, for apps that filter requests by hostname (the kubelet sends the pod IP).
 */
fun http(path: String, port: Int? = null, host: String? = null) = ProbeAction { probe, mainPort ->
  probe.withHttpGet(
      HTTPGetActionBuilder()
          .withPath(path)
          .withPort(IntOrString(port ?: mainPort()))
          .withHttpHeaders(
              host?.let { listOf(HTTPHeaderBuilder().withName("Host").withValue(it).build()) }
          )
          .withScheme("HTTP")
          .build()
  )
}

fun exec(vararg command: String) = ProbeAction { probe, _ ->
  probe.withExec(ExecActionBuilder().withCommand(command.toList()).build())
}

/** A probe's timing; unset fields keep the Kubernetes defaults. */
data class ProbeTiming(
    val initialDelay: Duration? = null,
    val period: Duration? = null,
    val timeout: Duration? = null,
    val failureThreshold: Int? = null,
)

internal fun probe(action: ProbeAction, timing: ProbeTiming, mainPort: () -> Int): Probe =
    action
        .applyTo(ProbeBuilder(), mainPort)
        .withInitialDelaySeconds(timing.initialDelay?.inWholeSeconds?.toInt())
        .withPeriodSeconds(timing.period?.inWholeSeconds?.toInt())
        .withTimeoutSeconds(timing.timeout?.inWholeSeconds?.toInt())
        .withFailureThreshold(timing.failureThreshold)
        .build()
