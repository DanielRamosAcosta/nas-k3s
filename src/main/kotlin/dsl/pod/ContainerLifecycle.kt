package dsl.pod

import io.fabric8.kubernetes.api.model.ExecActionBuilder
import io.fabric8.kubernetes.api.model.Lifecycle
import io.fabric8.kubernetes.api.model.LifecycleBuilder
import io.fabric8.kubernetes.api.model.LifecycleHandlerBuilder

internal class ContainerLifecycle {
  var postStart: List<String>? = null
  var preStop: List<String>? = null

  fun build(): Lifecycle? =
      if (postStart == null && preStop == null) null
      else
          LifecycleBuilder()
              .withPostStart(postStart?.let(::execHandler))
              .withPreStop(preStop?.let(::execHandler))
              .build()

  private fun execHandler(command: List<String>) =
      LifecycleHandlerBuilder().withExec(ExecActionBuilder().withCommand(command).build()).build()
}

fun ContainerScope.PostStart(vararg command: String) {
  lifecycle.postStart = command.toList()
}

fun ContainerScope.PreStop(vararg command: String) {
  lifecycle.preStop = command.toList()
}
