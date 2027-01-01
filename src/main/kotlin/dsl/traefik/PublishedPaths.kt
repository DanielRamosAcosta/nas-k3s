package dsl.traefik

/**
 * The paths of its host that an IngressRoute publishes. Each condition becomes a route of its own:
 * Traefik tries the longest rule first, so joining them would outrank the more specific routes.
 */
class PublishedPaths private constructor(internal val conditions: List<String>) {
  companion object {
    val All = PublishedPaths(listOf(""))

    fun only(vararg prefixes: String) = PublishedPaths(prefixes.map { " && PathPrefix(`$it`)" })

    fun allExcept(vararg prefixes: String) =
        PublishedPaths(listOf(prefixes.joinToString("") { " && !PathPrefix(`$it`)" }))

    fun allExceptRegexp(regex: String) = PublishedPaths(listOf(" && !PathRegexp(`$regex`)"))
  }
}
