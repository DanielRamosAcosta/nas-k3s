package namespaces.auth.authelia

import dsl.config.SnakeCase
import platform.templateVar

const val ADMINS_GROUP = "admins"

internal enum class AutheliaUser(
    val displayname: String,
    val apps: Set<SsoApp>,
    val email: String,
    val familyName: String,
    val givenName: String,
    val groups: List<String>,
    val locale: String,
    val password: AutheliaUserPassword,
    val picture: String,
    val zoneinfo: String,
) {
  ALEX(
      displayname = "Alex",
      apps =
          setOf(
              SsoApp.FACTURASCRIPTS,
              SsoApp.GRIMMORY,
              SsoApp.IMMICH,
              SsoApp.JELLYFIN,
              SsoApp.SEERR,
              SsoApp.SFTPGO,
          ),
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
      apps =
          setOf(
              SsoApp.FACTURASCRIPTS,
              SsoApp.GRIMMORY,
              SsoApp.IMMICH,
              SsoApp.JELLYFIN,
              SsoApp.SEERR,
              SsoApp.SFTPGO,
          ),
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
      apps = setOf(SsoApp.GRIMMORY, SsoApp.IMMICH, SsoApp.JELLYFIN, SsoApp.SEERR, SsoApp.SFTPGO),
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
      apps = SsoApp.entries.toSet(),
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
  GABRIEL(
      displayname = "Gabriel",
      apps = setOf(SsoApp.GRIMMORY, SsoApp.IMMICH, SsoApp.JELLYFIN, SsoApp.SEERR, SsoApp.SFTPGO),
      email = "gabrielramosacosta1@gmail.com",
      familyName = "Ramos Acosta",
      givenName = "Gabriel",
      groups = listOf(),
      locale = "es-ES",
      password = AutheliaUserPassword.USER_GABRIEL_PASSWORD,
      picture =
          "https://2.gravatar.com/avatar/f7454bbabbe58703669567dfe8bdeb80cfc79ffef303ca8f8ba12fc6238521c7?size=512&d=initials",
      zoneinfo = "Atlantic/Canary",
  ),
  HECTOR(
      displayname = "Héctor",
      apps = setOf(SsoApp.GRIMMORY, SsoApp.IMMICH, SsoApp.JELLYFIN, SsoApp.SEERR, SsoApp.SFTPGO),
      email = "hector.castro.g13@gmail.com",
      familyName = "Castro Galván",
      givenName = "Héctor",
      groups = listOf(),
      locale = "es-ES",
      password = AutheliaUserPassword.USER_HECTOR_PASSWORD,
      picture =
          "https://2.gravatar.com/avatar/5953705abd2657a7571c6e10ad64f68d853ae26812e0baa66a48c1a4f6152b50?size=512&d=initials",
      zoneinfo = "Atlantic/Canary",
  );

  val username = name.lowercase()
}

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
