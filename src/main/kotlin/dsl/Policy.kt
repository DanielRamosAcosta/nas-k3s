package dsl

enum class WorkloadKind {
  DEPLOYMENT,
  STATEFUL_SET,
  DAEMON_SET,
  JOB,
  CRON_JOB,
}

class WorkloadDefaults
internal constructor(val app: String, val kind: WorkloadKind, val name: String) {
  var selectorLabel = "app.kubernetes.io/name"
  val annotations = mutableMapOf<String, String>()
  val podLabels = mutableMapOf<String, String>()
  val podAnnotations = mutableMapOf<String, String>()
  var enableServiceLinks: Boolean? = null
  var failedJobsHistoryLimit: Int? = null
  var concurrencyPolicy: String? = null
  var nameByContent = true
  var user: Int? = null
  var restricted = false
  var hostUsers: Boolean? = null

  internal val selector
    get() = mapOf(selectorLabel to name)
}

fun interface WorkloadPolicy {
  fun WorkloadDefaults.apply()
}

internal fun AppScope.defaultsFor(kind: WorkloadKind, name: String) =
    WorkloadDefaults(this.name, kind, name).apply { root.policies.forEach { with(it) { apply() } } }
