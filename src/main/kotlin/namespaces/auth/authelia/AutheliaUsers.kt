package namespaces.auth.authelia

import dsl.config.SnakeCase
import platform.templateVar

/** Members of Authelia's `admins` group are admins in the apps that map it (Grafana, Argo CD). */
const val ADMINS_GROUP = "admins"

/** The NAS users; Authelia reads their hashed passwords from the sealed [AutheliaUserPassword]. */
internal enum class AutheliaUser(
    val displayname: String,
    val email: String,
    val familyName: String,
    val givenName: String,
    val groups: List<String>,
    val locale: String,
    val password: AutheliaUserPassword,
    val picture: String,
    val zoneinfo: String,
) {
  ADMIN(
      displayname = "Dani",
      email = "danielramosacosta1+admin@gmail.com",
      familyName = "Ramos Acosta",
      givenName = "Daniel",
      groups = listOf(ADMINS_GROUP),
      locale = "es-ES",
      password = AutheliaUserPassword.USER_ADMIN_PASSWORD,
      picture =
          "https://2.gravatar.com/avatar/bd9cf3cfa5c4875128bdd435d7f304403c6c883442670a1cd201abf85d3858d1?size=512&d=initials",
      zoneinfo = "Europe/Madrid",
  ),
  ALEX(
      displayname = "Alex",
      email = "alexsaxramos@gmail.com",
      familyName = "Ramos García",
      givenName = "Alexander",
      groups = listOf(),
      locale = "es-ES",
      password = AutheliaUserPassword.USER_ALEX_PASSWORD,
      picture =
          "https://2.gravatar.com/avatar/6bc544db0e0d3242bb0f72894672cfb24635d29f02a2c9164368a9612b923374?size=512&d=initials",
      zoneinfo = "Atlantic/Canary",
  ),
  ANA(
      displayname = "Ana",
      email = "ana_acosta@live.com",
      familyName = "Acosta García",
      givenName = "Ana",
      groups = listOf(),
      locale = "es-ES",
      password = AutheliaUserPassword.USER_ANA_PASSWORD,
      picture =
          "https://1.gravatar.com/avatar/c1bb07abcadf81a38641e42d64a3181ca22c3807b49abc49798ce72e9cf45007?size=512&d=initials",
      zoneinfo = "Atlantic/Canary",
  ),
  CRIS(
      displayname = "Cris",
      email = "ivhcristinaguardia@gmail.com",
      familyName = "Guardia Trujillo",
      givenName = "Cristina",
      groups = listOf(),
      locale = "es-ES",
      password = AutheliaUserPassword.USER_CRIS_PASSWORD,
      picture =
          "https://2.gravatar.com/avatar/3780877d4745ddac6f733933240f62fddc3c4ded1a78571ac710b36d6dd96673?size=512&d=initials",
      zoneinfo = "Europe/Madrid",
  ),
  DANI(
      displayname = "Dani",
      email = "danielramosacosta1@gmail.com",
      familyName = "Ramos Acosta",
      givenName = "Daniel",
      groups = listOf(ADMINS_GROUP),
      locale = "es-ES",
      password = AutheliaUserPassword.USER_DANI_PASSWORD,
      picture =
          "https://2.gravatar.com/avatar/bd9cf3cfa5c4875128bdd435d7f304403c6c883442670a1cd201abf85d3858d1?size=512&d=initials",
      zoneinfo = "Europe/Madrid",
  ),
  ALE(
      displayname = "Ale",
      email = "alejandrahdez105@gmail.com",
      familyName = "Hernández Hernández",
      givenName = "Alejandra",
      groups = listOf(),
      locale = "es-ES",
      password = AutheliaUserPassword.USER_ALE_PASSWORD,
      picture =
          "https://2.gravatar.com/avatar/77152eb68e52775a78fe63b08ce0b728ebc5bf7ea019fc01e0e08254bc7615f6?size=512&d=initials",
      zoneinfo = "Atlantic/Canary",
  ),
  GABRIEL(
      displayname = "Gabriel",
      email = "gabrielramosacosta1@gmail.com",
      familyName = "Ramos Acosta",
      givenName = "Gabriel",
      groups = listOf(),
      locale = "es-ES",
      password = AutheliaUserPassword.USER_GABRIEL_PASSWORD,
      picture =
          "https://2.gravatar.com/avatar/f7454bbabbe58703669567dfe8bdeb80cfc79ffef303ca8f8ba12fc6238521c7?size=512&d=initials",
      zoneinfo = "Atlantic/Canary",
  );

  val username = name.lowercase()
}

/**
 * Authelia's file authentication backend. Reference:
 * https://www.authelia.com/reference/guides/passwords/#yaml-format
 */
internal data class UsersDatabase(val users: Map<String, UserEntry>) : SnakeCase

internal data class UserEntry(
    val displayname: String,
    val email: String,
    val familyName: String,
    val givenName: String,
    val groups: List<String>,
    val locale: String,
    /** The password's hash, filled in by the render-config init container. */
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
                  email = it.email,
                  familyName = it.familyName,
                  givenName = it.givenName,
                  groups = it.groups,
                  locale = it.locale,
                  password = templateVar(it.password),
                  picture = it.picture,
                  zoneinfo = it.zoneinfo,
              )
        }
    )
