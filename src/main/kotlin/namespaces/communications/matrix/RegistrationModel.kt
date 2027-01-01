package namespaces.communications.matrix

import com.fasterxml.jackson.annotation.JsonProperty
import dsl.config.SnakeCase

internal data class Registration(
    val id: String,
    val url: String,
    val asToken: String,
    val hsToken: String,
    val senderLocalpart: String,
    val rateLimited: Boolean,
    @get:JsonProperty("de.sorunome.msc2409.push_ephemeral") val pushEphemeral: Boolean,
    @get:JsonProperty("org.matrix.msc3202") val msc3202: Boolean,
    val namespaces: RegistrationNamespaces,
) : SnakeCase

internal data class RegistrationNamespaces(val users: List<UserNamespace>)

internal data class UserNamespace(val regex: String, val exclusive: Boolean)
