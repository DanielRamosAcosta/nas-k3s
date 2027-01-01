package namespaces.databases

import dsl.networking.Reachable
import dsl.networking.ServiceRef
import dsl.sealedsecrets.SharedSealedEntry

interface DatabaseUser {
  val role: String
  val sealedPassword: String

  val databases: List<String>
    get() = listOf(role)
}

class DatabaseServer<U : DatabaseUser> internal constructor(private val service: ServiceRef) {
  fun login(user: U) = DatabaseLogin(service, user)
}

class DatabaseLogin internal constructor(service: ServiceRef, internal val user: DatabaseUser) :
    Reachable by service {
  val host = service.host
  val port = service.port
  val name = user.role
  val databases = user.databases
  val username = user.role

  fun password(purpose: String = "shared") =
      SharedSealedEntry(USER_PASSWORD_KEY, user.sealedPassword, purpose, clusterWide = true)
}

internal const val USER_PASSWORD_KEY = "USER_PASSWORD"
