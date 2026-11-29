package databases.postgres

import dsl.EnvScope
import dsl.SealedSecret

fun EnvScope.DatabasePassword(name: String, user: PostgresUser) {
  val secret =
      with(app) { SealedSecret("shared", mapOf(name to user.sealedPassword), clusterWide = true) }
  Secret(secret)
}
