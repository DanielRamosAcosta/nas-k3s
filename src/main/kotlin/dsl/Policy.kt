package dsl

enum class WorkloadKind {
  DEPLOYMENT,
  STATEFUL_SET,
  DAEMON_SET,
  JOB,
  CRON_JOB,
}

/** What a workload gets unless its own definition says otherwise; policies fill it in. */
class WorkloadDefaults
internal constructor(val app: String, val kind: WorkloadKind, val name: String) {
  /** Label carrying the workload name, shared by its selector, pods and Service. */
  var selectorLabel = "app.kubernetes.io/name"
  /** Annotations of the workload object itself, not of its pods. */
  val annotations = mutableMapOf<String, String>()
  val podLabels = mutableMapOf<String, String>()
  val podAnnotations = mutableMapOf<String, String>()
  var enableServiceLinks: Boolean? = null
  var failedJobsHistoryLimit: Int? = null
  var concurrencyPolicy: String? = null
  /** Whether a Job's name ends in a hash of its content. */
  var nameByContent = true
  /** User and group its pods run as; null leaves it to each image. */
  var user: Int? = null
  /**
   * No root, capabilities, privilege escalation, API token or writes outside its volumes. What a
   * workload cannot do without, its own definition asks for.
   */
  var restricted = false
}

/** A decision applied to every workload of the [render], e.g. an annotation they all need. */
fun interface WorkloadPolicy {
  fun WorkloadDefaults.apply()
}

internal fun AppScope.defaultsFor(kind: WorkloadKind, name: String) =
    WorkloadDefaults(this.name, kind, name).apply { root.policies.forEach { with(it) { apply() } } }
