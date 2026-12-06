package dsl.pod

import imports.k8s.ExecAction
import imports.k8s.HttpGetAction
import imports.k8s.HttpHeader
import imports.k8s.IntOrString
import imports.k8s.Probe
import imports.k8s.TcpSocketAction
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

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

internal fun readinessProbe(action: ProbeAction, mainPort: () -> Int): Probe =
    action
        .applyTo(Probe.builder(), mainPort)
        .initialDelaySeconds(5)
        .periodSeconds(10)
        .timeoutSeconds(5)
        .failureThreshold(3)
        .build()

internal fun livenessProbe(action: ProbeAction, mainPort: () -> Int): Probe =
    action
        .applyTo(Probe.builder(), mainPort)
        .initialDelaySeconds(15)
        .periodSeconds(30)
        .timeoutSeconds(5)
        .failureThreshold(3)
        .build()

internal val DEFAULT_STARTUP_TIMEOUT = 5.minutes
private val STARTUP_PERIOD = 10.seconds

internal fun startupProbe(action: ProbeAction, timeout: Duration, mainPort: () -> Int): Probe =
    action
        .applyTo(Probe.builder(), mainPort)
        .periodSeconds(STARTUP_PERIOD.inWholeSeconds.toInt())
        .timeoutSeconds(5)
        .failureThreshold((timeout / STARTUP_PERIOD).toInt())
        .build()
