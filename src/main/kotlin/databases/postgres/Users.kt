package databases.postgres

import dsl.AppScope
import dsl.ScriptJob
import dsl.SealedSecret
import dsl.SealedSecretRef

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
      Env("USER_NAME", user.role)
      Env(password)
      Env(admin)
    }
  }

  // postgres-exporter reuses this password as DATA_SOURCE_PASS.
  val monitoring = SealedSecret("monitoring", Secrets.monitoring)
  ScriptJob("create-monitoring-user", image) {
    Env(monitoring)
    Env(admin)
  }
}
