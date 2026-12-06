package namespaces.databases

import dsl.AppScope
import dsl.config.SealedSecret
import dsl.config.SealedSecretRef
import dsl.workloads.ScriptJob

/**
 * One Job per user running `<db>.create-user.sh`: idempotently creates the role and its database.
 */
context(scope: AppScope)
internal fun CreateUserJobs(users: List<DatabaseUser>, image: String, admin: SealedSecretRef) {
  users.forEach { user ->
    val password =
        SealedSecret(
            "create-user-${user.role}",
            mapOf("USER_PASSWORD" to user.sealedPassword),
            clusterWide = true,
        )
    ScriptJob("create-user-${user.role}", image, script = "${scope.name}.create-user.sh") {
      Env {
        Value("USER_NAME", user.role)
        Secret(password)
        Secret(admin)
      }
    }
  }
}

internal const val MONITORING_ROLE = "monitoring"

/** The [MONITORING_ROLE], whose password the database's exporter reuses. */
context(_: AppScope)
internal fun CreateMonitoringUserJob(
    image: String,
    admin: SealedSecretRef,
    sealedPassword: Map<String, String>,
) {
  val monitoring = SealedSecret("monitoring", sealedPassword)
  ScriptJob("create-monitoring-user", image) {
    Env {
      Secret(monitoring)
      Secret(admin)
    }
  }
}
