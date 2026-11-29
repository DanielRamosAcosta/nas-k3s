package namespaces.databases.postgres

import dsl.AppScope
import dsl.config.SealedSecret
import dsl.config.SealedSecretRef
import dsl.workloads.ScriptJob

context(_: AppScope)
internal fun Users(image: String, admin: SealedSecretRef) {
  PostgresUser.entries.forEach { user ->
    val password =
        SealedSecret(
            "create-user-${user.role}",
            mapOf("USER_PASSWORD" to user.sealedPassword),
            clusterWide = true,
        )
    ScriptJob("create-user-${user.role}", image, script = "postgres.create-user.sh") {
      Env {
        Value("USER_NAME", user.role)
        Secret(password)
        Secret(admin)
      }
    }
  }

  // postgres-exporter reuses this password as DATA_SOURCE_PASS.
  val monitoring = SealedSecret("monitoring", Secrets.monitoring)
  ScriptJob("create-monitoring-user", image) {
    Env {
      Secret(monitoring)
      Secret(admin)
    }
  }
}
