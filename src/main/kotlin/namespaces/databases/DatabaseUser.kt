package namespaces.databases

import dsl.networking.ServiceRef
import dsl.sealedsecrets.SealedSecret
import dsl.sealedsecrets.SharedSealedEntry

/**
 * A database role + the [databases] it owns, the first named [role]. Its password is sealed
 * cluster-wide, so the very same ciphertext unseals both in the database (to create the user) and
 * in the app (to connect): a single place to rotate it.
 */
interface DatabaseUser {
  val role: String
  val sealedPassword: String

  /** Its own database first, then any other its app splits its data into. */
  val databases: List<String>
    get() = listOf(role)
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
  val databases = user.databases
  val username = user.role

  /**
   * The login's password, which [SealedSecret] emits as the app's own copy,
   * `<app>-<purpose>-sealed-secret`, under the same key as the database's copy.
   */
  fun password(purpose: String = "shared") =
      SharedSealedEntry(USER_PASSWORD_KEY, user.sealedPassword, purpose, clusterWide = true)
}

/**
 * The key every copy of a user's password is stored under, the database's and the apps' alike: one
 * ciphertext, one entry name, so apps name only the variable they read it into.
 */
internal const val USER_PASSWORD_KEY = "USER_PASSWORD"
