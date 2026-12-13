package namespaces.databases

import dsl.AppScope
import dsl.config.SecretRef
import dsl.networking.ServiceRef
import dsl.sealedsecrets.SealedKey
import dsl.sealedsecrets.SealedSecret
import platform.ScriptJob

/**
 * One Job per user running `<db>.create-user.sh`: idempotently creates the role and its database in
 * [server], which the script reaches through the variable [hostVariable].
 */
context(scope: AppScope)
internal fun CreateUserJobs(
    users: List<DatabaseUser>,
    image: String,
    admin: SecretRef,
    hostVariable: String,
    server: ServiceRef,
) {
  users.forEach { user ->
    val password =
        SealedSecret(
            mapOf("USER_PASSWORD" to user.sealedPassword),
            purpose = "create-user-${user.role}",
            clusterWide = true,
        )
    ScriptJob("create-user-${user.role}", image, script = "${scope.name}.create-user.sh") {
      Env {
        Value("USER_NAME", user.role)
        Value(hostVariable, server.name)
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
    admin: SecretRef,
    sealedPassword: Collection<SealedKey>,
    hostVariable: String,
    server: ServiceRef,
) {
  val monitoring = SealedSecret(sealedPassword, purpose = "monitoring")
  ScriptJob("create-monitoring-user", image) {
    Env {
      Value(hostVariable, server.name)
      Secret(monitoring)
      Secret(admin)
    }
  }
}
