package dsl.pod

import io.fabric8.kubernetes.api.model.CapabilitiesBuilder
import io.fabric8.kubernetes.api.model.SecurityContext
import io.fabric8.kubernetes.api.model.SecurityContextBuilder

internal class ContainerSecurity(restricted: Boolean) {
  var allowPrivilegeEscalation: Boolean? = if (restricted) false else null
  var keptCapabilities: List<String>? = if (restricted) emptyList() else null
  var readOnlyRootFilesystem: Boolean? = if (restricted) true else null

  fun build(): SecurityContext? =
      if (
          listOf(allowPrivilegeEscalation, keptCapabilities, readOnlyRootFilesystem).all {
            it == null
          }
      )
          null
      else
          SecurityContextBuilder()
              .withAllowPrivilegeEscalation(allowPrivilegeEscalation)
              .withCapabilities(
                  keptCapabilities?.let {
                    CapabilitiesBuilder().withDrop("ALL").withAdd(it).build()
                  }
              )
              .withReadOnlyRootFilesystem(readOnlyRootFilesystem)
              .build()
}

fun ContainerScope.Unprivileged(vararg keep: String) {
  security.allowPrivilegeEscalation = false
  security.keptCapabilities = keep.toList()
}

fun ContainerScope.WritableRootFilesystem() {
  security.readOnlyRootFilesystem = null
}
