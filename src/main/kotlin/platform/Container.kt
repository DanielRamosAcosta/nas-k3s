package platform

import dsl.pod.ContainerScope
import dsl.pod.EnvScope
import dsl.pod.Limit
import dsl.pod.Liveness
import dsl.pod.ProbeAction
import dsl.pod.ProbeTiming
import dsl.pod.Readiness
import dsl.pod.Startup
import dsl.prometheus.Scrape
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

fun ContainerScope.Port(number: Int) = Port("http", number)

fun ContainerScope.MetricsPort(number: Int, path: String = "/metrics") {
  Port("metrics", number)
  Scrape(number, path)
}

const val DEVICE_DOMAIN = "squat.ai"
const val GPU_DEVICE = "dri"
const val DISKS_DEVICE = "disks"

fun ContainerScope.Gpu() = Limit("$DEVICE_DOMAIN/$GPU_DEVICE", 1)

fun ContainerScope.Disks() = Limit("$DEVICE_DOMAIN/$DISKS_DEVICE", 1)

private val READINESS = ProbeTiming(5.seconds, 10.seconds, 5.seconds, failureThreshold = 3)
private val LIVENESS = ProbeTiming(15.seconds, 30.seconds, 5.seconds, failureThreshold = 3)
private val STARTUP_PERIOD = 10.seconds

private fun startupWithin(timeout: Duration) =
    ProbeTiming(
        period = STARTUP_PERIOD,
        timeout = 5.seconds,
        failureThreshold = (timeout / STARTUP_PERIOD).toInt(),
    )

fun ContainerScope.StandardProbes(action: ProbeAction) {
  Readiness(action, READINESS)
  Liveness(action, LIVENESS)
}

fun ContainerScope.ProbesWithStartup(action: ProbeAction, startupTimeout: Duration = 5.minutes) {
  StandardProbes(action)
  Startup(action, startupWithin(startupTimeout))
}

/** No liveness probe: a database must never be killed for being slow to answer. */
fun ContainerScope.StatefulProbes(action: ProbeAction) {
  Readiness(action, READINESS)
  Startup(action, startupWithin(5.minutes))
}

fun EnvScope.Timezone() = Value("TZ", TIMEZONE)

fun EnvScope.Variables(vararg values: Pair<String, Any>) =
    ConfigMap("$workloadName-config-env", *values)
