package namespaces.databases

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

fun EnvScope.DatabasePassword(name: String, user: DatabaseUser) =
    SealedSecret(mapOf(name to user.sealedPassword), purpose = "shared", clusterWide = true)
