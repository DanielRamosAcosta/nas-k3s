package namespaces.system.crowdsec

import com.fasterxml.jackson.annotation.JsonIgnore

data class Whitelist(
    val name: String,
    val description: String,
    val filter: Expr,
    val whitelist: WhitelistRule,
) {
  @get:JsonIgnore val fileName = "${name.substringAfter('/')}.yaml"
}

data class WhitelistRule(
    val reason: String,
    val expression: List<Expr>,
)

data class LeakyScenario(
    val name: String,
    val description: String,
    val filter: Expr,
    val groupby: Field,
    val capacity: Int,
    val leakspeed: String,
    val blackhole: String,
    val labels: ScenarioLabels,
) {
  val type = "leaky"

  @get:JsonIgnore val fileName = "${name.substringAfter('/')}.yaml"
}

data class ScenarioLabels(
    val service: String,
    val type: String,
    val remediation: Boolean,
)
