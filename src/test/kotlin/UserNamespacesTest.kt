import dsl.App
import dsl.AppScope
import dsl.RootScope
import dsl.WorkloadPolicy
import dsl.manifestTree
import dsl.pod.PodScope
import dsl.pod.RequireOwnUserNamespace
import dsl.workloads.CronJob
import dsl.workloads.Deployment
import dsl.workloads.Schedule
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import platform.NasPolicies

class UserNamespacesTest {
  @Test
  fun `a pod gets its own without declaring it`() {
    assertEquals("false", hostUsersOf { Container("image") })
  }

  @Test
  fun `a cron job gets its own too`() {
    val root = nas { CronJob("nightly", Schedule.daily(1)) { Container("image") } }
    val spec = manifestTree(root.apps.single().objects.single())
    assertFalse(spec.at("/spec/jobTemplate/spec/template/spec/hostUsers").asBoolean(true))
  }

  @Test
  fun `a pod can declare that it needs the users of the host`() {
    val hostUsers = hostUsersOf {
      HostUsers()
      Container("image")
    }
    assertEquals("true", hostUsers)
  }

  @Test
  fun `the network or the processes of the host rule it out`() {
    assertEquals("", hostUsersOf { HostNetwork() })
    assertEquals("", hostUsersOf { hostPID = true })
  }

  @Test
  fun `rejects a pod left out without declaring it`() {
    val withoutPolicy = emptyList<WorkloadPolicy>()
    val error =
        assertThrows(IllegalStateException::class.java) {
          nas(withoutPolicy) { Deployment { Container("image") } }
        }
    assertEquals(
        "Pods on the user namespace of the host without HostUsers(): [app]",
        error.message,
    )
  }
}

private fun hostUsersOf(pod: PodScope.() -> Unit): String {
  val root = nas { Deployment { pod() } }
  return manifestTree(root.apps.single().objects.single())
      .at("/spec/template/spec/hostUsers")
      .asString("")
}

private fun nas(
    policies: List<WorkloadPolicy> = NasPolicies,
    content: AppScope.() -> Unit,
) =
    RootScope(policies).apply {
      App("app", "media") { content() }
      RequireOwnUserNamespace()
    }
