package namespaces.databases

import dsl.networking.ServiceRef
import dsl.pod.EnvScope
import dsl.sealedsecrets.SealedSecret

/**
 * A database role + database named [role]. Its password is sealed cluster-wide, so the very same
 * ciphertext unseals both in the database (to create the user) and in the app (to connect): a
 * single place to rotate it.
 */
interface DatabaseUser {
  val role: String
  val sealedPassword: String
}

/** A database server whose users are [U]: a Postgres server only logs in Postgres users. */
class DatabaseServer<U : DatabaseUser>
internal constructor(private val service: ServiceRef, private val jdbcScheme: String) {
  fun login(user: U) = DatabaseLogin(service, user, jdbcScheme)
}

/** What an app needs to connect to its own database. */
class DatabaseLogin
internal constructor(service: ServiceRef, internal val user: DatabaseUser, jdbcScheme: String) {
  val host = service.host
  val port = service.port
  val name = user.role
  val username = user.role
  val jdbcUrl = "jdbc:$jdbcScheme://$host:$port/$name"
}

/** The login's password, as the app-side copy of the user's sealed password. */
fun EnvScope.DatabasePassword(name: String, login: DatabaseLogin) {
  val password = mapOf(name to login.user.sealedPassword)
  Secret(with(app) { SealedSecret(password, purpose = "shared", clusterWide = true) })
}
