import dsl.App
import dsl.RootScope
import dsl.pod.Limits
import dsl.pod.Memory
import dsl.pod.Mi
import dsl.pod.PodScope
import dsl.pod.RequireMemoryLimits
import dsl.workloads.CronJob
import dsl.workloads.Deployment
import dsl.workloads.Schedule
import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import platform.NasPolicies

class MemoryLimitsTest {
  @Test
  fun `accepts containers that declare their memory`() {
    assertDoesNotThrow { deployment { Container("image") { Memory(32.Mi, 64.Mi) } } }
  }

  @Test
  fun `rejects a container without memory`() {
    assertRejected("app/app") { deployment { Container("image") } }
  }

  @Test
  fun `rejects a limit without a request, which would reserve all of it`() {
    assertRejected("app/app") { deployment { Container("image") { Limits(memory = 64.Mi) } } }
  }

  @Test
  fun `rejects an init container without memory`() {
    assertRejected("app/setup") {
      deployment {
        InitContainer("setup", "image")
        Container("image") { Memory(32.Mi, 64.Mi) }
      }
    }
  }

  @Test
  fun `looks inside the cron jobs`() {
    assertRejected("app-nightly/nightly") {
      check { App("app", "media") { CronJob("nightly", Schedule.daily(1)) { Container("image") } } }
    }
  }
}

private fun deployment(content: PodScope.() -> Unit) = check {
  App("app", "media") { Deployment { content() } }
}

private fun check(content: RootScope.() -> Unit) {
  RootScope(NasPolicies).apply {
    content()
    RequireMemoryLimits()
  }
}

private fun assertRejected(container: String, declare: () -> Unit) {
  val error = assertThrows(IllegalStateException::class.java) { declare() }
  assertEquals("Containers without Memory(typical, max): [$container]", error.message)
}
