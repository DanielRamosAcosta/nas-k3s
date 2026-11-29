package dsl

import imports.k8s.ExecAction
import imports.k8s.HttpGetAction
import imports.k8s.IntOrString
import imports.k8s.Probe
import imports.k8s.TcpSocketAction

fun interface ProbeAction {
  fun applyTo(probe: Probe.Builder): Probe.Builder
}

fun tcp(port: Int) = ProbeAction {
  it.tcpSocket(TcpSocketAction.builder().port(IntOrString.fromNumber(port)).build())
}

fun http(path: String, port: Int) = ProbeAction {
  it.httpGet(
      HttpGetAction.builder().path(path).port(IntOrString.fromNumber(port)).scheme("HTTP").build()
  )
}

fun exec(vararg command: String) = ProbeAction {
  it.exec(ExecAction.builder().command(command.toList()).build())
}

internal fun readinessProbe(action: ProbeAction): Probe =
    action
        .applyTo(Probe.builder())
        .initialDelaySeconds(5)
        .periodSeconds(10)
        .timeoutSeconds(5)
        .failureThreshold(3)
        .build()

internal fun livenessProbe(action: ProbeAction): Probe =
    action
        .applyTo(Probe.builder())
        .initialDelaySeconds(15)
        .periodSeconds(30)
        .timeoutSeconds(5)
        .failureThreshold(3)
        .build()

internal fun startupProbe(action: ProbeAction): Probe =
    action.applyTo(Probe.builder()).periodSeconds(10).timeoutSeconds(5).failureThreshold(30).build()
