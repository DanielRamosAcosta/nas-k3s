package namespaces.auth.authelia

import dsl.config.SnakeCase
import platform.templateVar

internal data class UsersDatabase(val users: Map<String, UserEntry>) : SnakeCase

internal data class UserEntry(
    val displayname: String,
    val email: String,
    val familyName: String,
    val givenName: String,
    val groups: List<String>,
    val locale: String,
    val password: String,
    val picture: String,
    val zoneinfo: String,
)

internal fun usersDatabase() =
    UsersDatabase(
        AutheliaUser.entries.associate {
          it.username to
              UserEntry(
                  displayname = it.displayname,
                  email = templateVar(it.email),
                  familyName = templateVar(it.familyName),
                  givenName = it.givenName,
                  groups = it.groups,
                  locale = it.locale,
                  password = templateVar(it.password),
                  picture = templateVar(it.picture),
                  zoneinfo = it.zoneinfo,
              )
        }
    )
