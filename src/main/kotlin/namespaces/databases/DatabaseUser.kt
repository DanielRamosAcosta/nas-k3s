package namespaces.databases

import dsl.AppScope
import dsl.config.SecretRef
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
class DatabaseServer<U : DatabaseUser> internal constructor(private val service: ServiceRef) {
  fun login(user: U) = DatabaseLogin(service, user)
}

/** What an app needs to connect to its own database. */
class DatabaseLogin internal constructor(service: ServiceRef, internal val user: DatabaseUser) {
  val host = service.host
  val port = service.port
  val name = user.role
  val username = user.role
}

/**
 * The login's password as Secret `<app>-<purpose>-sealed-secret`, under [key]: the app's copy of
 * the user's sealed password, since a Secret is only readable from its own namespace.
 */
context(_: AppScope)
fun DatabaseLogin.PasswordSecret(key: String, purpose: String = "shared"): SecretRef =
    SealedSecret(mapOf(key to user.sealedPassword), purpose = purpose, clusterWide = true)

/** The login's password as the variable [name], from Secret `<app>-<purpose>-sealed-secret`. */
fun EnvScope.DatabasePassword(name: String, login: DatabaseLogin, purpose: String = "shared") {
  Secret(with(app) { login.PasswordSecret(key = name, purpose = purpose) })
}
