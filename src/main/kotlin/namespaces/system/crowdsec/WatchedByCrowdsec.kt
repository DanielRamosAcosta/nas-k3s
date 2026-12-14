package namespaces.system.crowdsec

/** An app that tunes CrowdSec's detection of its own traffic, which CrowdSec gathers. */
interface WatchedByCrowdsec {
  val whitelists: List<Whitelist>
    get() = emptyList()

  val scenarios: List<LeakyScenario>
    get() = emptyList()
}
