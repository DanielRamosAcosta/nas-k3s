package namespaces.arr.recyclarr

import com.fasterxml.jackson.annotation.JsonProperty
import dsl.config.SnakeCase
import dsl.config.Verbatim

/**
 * The subset of `recyclarr.yml` we set, one instance per app. Reference:
 * https://recyclarr.dev/reference/configuration/
 */
internal data class RecyclarrConfig(
    val radarr: Map<String, Instance>,
    val sonarr: Map<String, Instance>,
) : SnakeCase

internal data class Instance(
    val baseUrl: String,
    val apiKey: Verbatim,
    val qualityProfiles: List<QualityProfile>,
    val customFormats: List<CustomFormatScores>,
) {
  val deleteOldCustomFormats = true
  val mediaManagement = MediaManagement()
}

/** A proper outranks any custom format score, so an English one would replace a Spanish release. */
internal class MediaManagement {
  val propersAndRepacks = "do_not_prefer"
}

internal data class QualityProfile(
    val name: String,
    val upgrade: Upgrade,
    val qualities: List<Quality>,
    val minFormatScore: Int,
) {
  val resetUnmatchedScores = Toggle(enabled = true)

  /** Unlisted qualities, such as remuxes, rank above the listed ones, which never replace them. */
  val qualitySort = "bottom"
}

internal data class Upgrade(
    val untilQuality: String,
    val untilScore: Int,
) {
  val allowed = true
}

internal data class Toggle(val enabled: Boolean)

/** A quality, or a group of [qualities] ranked as one. */
internal data class Quality(val name: String, val qualities: List<String>? = null)

internal data class CustomFormatScores(
    val trashIds: List<String>,
    val assignScoresTo: List<ProfileScore>,
)

internal data class ProfileScore(val name: String, val score: Int)

/** `settings.yml`: where our own custom formats are. */
internal data class RecyclarrSettings(val resourceProviders: List<ResourceProvider>) : SnakeCase

internal data class ResourceProvider(val service: String, val path: String) {
  val name = service
  val type = "custom-formats"
}

/** A custom format in the TRaSH guides' JSON, which keeps Radarr's camelCase but for its id. */
internal data class CustomFormat(
    @get:JsonProperty("trash_id") val trashId: String,
    val name: String,
    val specifications: List<Specification>,
) {
  val includeCustomFormatWhenRenaming = false
}

internal data class Specification(
    val name: String,
    val implementation: String,
    val fields: Map<String, Any>,
    val negate: Boolean = false,
) {
  val required = true
}
