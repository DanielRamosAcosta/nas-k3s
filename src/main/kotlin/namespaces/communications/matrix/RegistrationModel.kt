package namespaces.communications.matrix

import com.fasterxml.jackson.annotation.JsonProperty
import dsl.config.SnakeCase

/**
 * An appservice registration, which tells Synapse where the bridge listens and which users are its
 * own. Reference: https://spec.matrix.org/latest/application-service-api/#registration
 */
internal data class Registration(
    val id: String,
    val url: String,
    /** The token the bridge presents to Synapse. */
    val asToken: String,
    /** The token Synapse presents to the bridge. */
    val hsToken: String,
    val senderLocalpart: String,
    val rateLimited: Boolean,
    /** Delivers typing, receipts and presence to the bridge (MSC2409). */
    @get:JsonProperty("de.sorunome.msc2409.push_ephemeral") val pushEphemeral: Boolean,
    /** Delivers to-device messages and device lists to the bridge (MSC3202). */
    @get:JsonProperty("org.matrix.msc3202") val msc3202: Boolean,
    val namespaces: RegistrationNamespaces,
) : SnakeCase

internal data class RegistrationNamespaces(val users: List<UserNamespace>)

internal data class UserNamespace(val regex: String, val exclusive: Boolean)
