package namespaces.media.seerr

/**
 * The subset of Seerr's `settings.json` we set: Seerr merges it with its defaults and generates its
 * own keys. Reference:
 * https://github.com/seerr-team/seerr/blob/develop/server/lib/settings/index.ts
 */
internal data class SeerrSettings(
    val main: Main,
    val jellyfin: JellyfinServer,
    val oidc: Oidc,
    val radarr: List<ServarrServer>,
    val sonarr: List<ServarrServer>,
    val public: Public,
    val notifications: Notifications,
)

/** [discoverRegion]: without it, Seerr takes the file for an old one and resets both regions. */
internal data class Main(
    val localLogin: Boolean,
    val mediaServerLogin: Boolean,
    val oidcLogin: Boolean,
    val discoverRegion: String,
    val streamingRegion: String,
    /** 2 is Jellyfin. */
    val mediaServerType: Int,
    val locale: String,
)

/** [serverId] and the ids of the [libraries] are the ones Jellyfin gave them. */
internal data class JellyfinServer(
    val name: String,
    val ip: String,
    val port: Int,
    val externalHostname: String,
    val libraries: List<Library>,
    val serverId: String,
    val apiKey: String,
)

/** [type]: `movie` or `show`. */
internal data class Library(
    val id: String,
    val name: String,
    val enabled: Boolean,
    val type: String,
)

internal data class Oidc(val providers: List<OidcLogin>)

/** [newUserLogin]: creates the user the first time someone logs in. */
internal data class OidcLogin(
    val slug: String,
    val name: String,
    val issuerUrl: String,
    val clientId: String,
    val clientSecret: String,
    val logo: String,
    val scopes: String,
    val newUserLogin: Boolean,
)

/**
 * A Radarr or Sonarr that takes the requests. Seerr has no defaults for the items of a list, so
 * every field is here; the ones only one of the two has are null in the other.
 */
internal data class ServarrServer(
    val id: Int,
    val name: String,
    val hostname: String,
    val port: Int,
    val apiKey: String,
    val activeProfileId: Int,
    val activeProfileName: String,
    val activeDirectory: String,
    /** Where the links to the app point: it is only reachable through a port-forward. */
    val externalUrl: String,
    val useSsl: Boolean = false,
    val baseUrl: String = "",
    val tags: List<Int> = emptyList(),
    val is4k: Boolean = false,
    val isDefault: Boolean = true,
    val syncEnabled: Boolean = true,
    val preventSearch: Boolean = false,
    val tagRequests: Boolean = false,
    val minimumAvailability: String? = null,
    val activeLanguageProfileId: Int? = null,
    val animeSeriesType: String? = null,
    val activeAnimeDirectory: String? = null,
    val animeTags: List<Int>? = null,
    val enableSeasonFolders: Boolean? = null,
    val monitorNewItems: String? = null,
)

/** [initialized]: skips the setup wizard. */
internal data class Public(val initialized: Boolean)

internal data class Notifications(val agents: Agents)

internal data class Agents(val email: Email)

internal data class Email(val enabled: Boolean, val options: EmailOptions)

internal data class EmailOptions(
    val emailFrom: String,
    val senderName: String,
    val smtpHost: String,
    val smtpPort: Int,
    val allowSelfSigned: Boolean,
)
