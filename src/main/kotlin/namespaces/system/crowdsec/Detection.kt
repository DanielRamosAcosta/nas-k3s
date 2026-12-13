package namespaces.system.crowdsec

import com.fasterxml.jackson.annotation.JsonIgnore

/**
 * A parser that discards the matching events, so that no scenario counts them. Reference:
 * https://docs.crowdsec.net/docs/next/log_processor/whitelist/introduction
 */
data class Whitelist(
    /** `<author>/<name>`. */
    val name: String,
    val description: String,
    /** Events the whitelist looks at. */
    val filter: String,
    val whitelist: WhitelistRule,
) {
  @get:JsonIgnore val fileName = "${name.substringAfter('/')}.yaml"
}

data class WhitelistRule(
    val reason: String,
    /** Expressions over the event; any one that holds discards it. */
    val expression: List<String>,
)

/**
 * A leaky bucket per [groupby]: it overflows, raising an alert, when more than [capacity] events
 * arrive faster than one per [leakspeed]. Reference:
 * https://docs.crowdsec.net/docs/next/log_processor/scenarios/format
 */
data class LeakyScenario(
    /** `<author>/<name>`. */
    val name: String,
    val description: String,
    /** Events the bucket counts. */
    val filter: String,
    val groupby: String,
    val capacity: Int,
    val leakspeed: String,
    /** How long an overflowed bucket stays silent, so one attack raises one alert. */
    val blackhole: String,
    val labels: ScenarioLabels,
) {
  val type = "leaky"

  @get:JsonIgnore val fileName = "${name.substringAfter('/')}.yaml"
}

data class ScenarioLabels(
    val service: String,
    val type: String,
    /** The alert becomes a ban decision for the bouncers. */
    val remediation: Boolean,
)
