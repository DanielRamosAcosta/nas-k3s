package namespaces.system.crowdsec

interface WatchedByCrowdsec {
  val whitelists: List<Whitelist>
    get() = emptyList()

  val scenarios: List<LeakyScenario>
    get() = emptyList()
}
