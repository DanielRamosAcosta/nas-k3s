package dsl.pod

import kotlin.time.Duration
import org.cdk8s.plus33.k8s.ExecAction
import org.cdk8s.plus33.k8s.HttpGetAction
import org.cdk8s.plus33.k8s.HttpHeader
import org.cdk8s.plus33.k8s.IntOrString
import org.cdk8s.plus33.k8s.Probe
import org.cdk8s.plus33.k8s.TcpSocketAction

/** What a probe checks. Without an explicit port it targets the container's main (first) port. */
fun interface ProbeAction {
  fun applyTo(probe: Probe.Builder, mainPort: () -> Int): Probe.Builder
}

fun tcp(port: Int? = null) = ProbeAction { probe, mainPort ->
  probe.tcpSocket(
      TcpSocketAction.builder().port(IntOrString.fromNumber(port ?: mainPort())).build()
  )
}

/**
 * [host]: `Host` header, for apps that filter requests by hostname (the kubelet sends the pod IP).
 */
fun http(path: String, port: Int? = null, host: String? = null) = ProbeAction { probe, mainPort ->
  probe.httpGet(
      HttpGetAction.builder()
          .path(path)
          .port(IntOrString.fromNumber(port ?: mainPort()))
          .httpHeaders(host?.let { listOf(HttpHeader.builder().name("Host").value(it).build()) })
          .scheme("HTTP")
          .build()
  )
}

fun exec(vararg command: String) = ProbeAction { probe, _ ->
  probe.exec(ExecAction.builder().command(command.toList()).build())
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
        .applyTo(Probe.builder(), mainPort)
        .initialDelaySeconds(timing.initialDelay?.inWholeSeconds?.toInt())
        .periodSeconds(timing.period?.inWholeSeconds?.toInt())
        .timeoutSeconds(timing.timeout?.inWholeSeconds?.toInt())
        .failureThreshold(timing.failureThreshold)
        .build()
