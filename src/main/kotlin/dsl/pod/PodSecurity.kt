package dsl.pod

import io.fabric8.kubernetes.api.model.PodSecurityContext
import io.fabric8.kubernetes.api.model.PodSecurityContextBuilder
import io.fabric8.kubernetes.api.model.SeccompProfileBuilder

private const val ROOT = 0

internal class PodSecurity(var user: Int?, private val restricted: Boolean) {
  var supplementalGroups: List<Int>? = null

  fun build(): PodSecurityContext? =
      if (!restricted && user == null && supplementalGroups == null) null
      else
          PodSecurityContextBuilder()
              .withRunAsUser(user?.toLong())
              .withRunAsGroup(user?.toLong())
              .withSupplementalGroups(supplementalGroups?.map { it.toLong() })
              .withRunAsNonRoot(if (restricted && user != ROOT) true else null)
              .withSeccompProfile(
                  if (restricted) SeccompProfileBuilder().withType("RuntimeDefault").build()
                  else null
              )
              .build()
}

fun PodScope.RunAsRoot() {
  security.user = ROOT
}

fun PodScope.SupplementalGroups(vararg groups: Int) {
  security.supplementalGroups = groups.toList()
}
