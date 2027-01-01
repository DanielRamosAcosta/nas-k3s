package namespaces.system.crowdsec

import dsl.AppScope
import dsl.config.SecretKey
import dsl.config.single
import dsl.config.toValues
import dsl.config.toYaml
import dsl.helm.HelmChart
import dsl.networking.ServiceRef
import dsl.prometheus.podScrapeAnnotations
import dsl.sealedsecrets.SealedSecret
import namespaces.databases.postgres.Postgres
import namespaces.databases.postgres.PostgresUser
import namespaces.monitoring.loki.Loki
import platform.Cluster
import platform.Namespace
import platform.NasApp
import versions.Charts

/**
 * Detects attacks in Traefik's logs and bans their IPs: the agents read the logs, the LAPI keeps
 * the decisions and serves them to the bouncers.
 */
object Crowdsec : NasApp("crowdsec", Namespace.SYSTEM) {
  private const val METRICS_PORT = 6060

  /**
   * Created in the cluster when the instance registered with the Central API, not from git. Losing
   * it means enrolling a new instance in the CrowdSec Console.
   */
  private const val CENTRAL_API_CREDENTIALS = "crowdsec-capi-credentials"

  private val lapiService = ServiceRef("crowdsec-lapi", 8080, namespace.value)
  private val bouncerKey = sealedSecret(CrowdsecBouncerKey.entries, purpose = "bouncer-key")
  val lapi = CrowdsecLapi(lapiService, bouncerKey)

  private val withoutCapabilities = ContainerSecurity(Capabilities(drop = listOf("ALL")))

  override fun AppScope.declare(cluster: Cluster) {
    val db = Postgres.login(PostgresUser.CROWDSEC)
    val watched = cluster.all<WatchedByCrowdsec>()
    val whitelists = watched.flatMap { it.whitelists }.sortedBy { it.name }
    val scenarios = watched.flatMap { it.scenarios }.sortedBy { it.name }
    // Without it the chart renders the LAPI secrets with random values on every synth (its lookup
    // of the live Secret cannot reach the cluster), publishing them and restarting the LAPI.
    val lapiSecret = SealedSecret(CrowdsecLapiSecret.entries, purpose = "lapi")
    val bouncerKey = SealedSecret(bouncerKey)
    val dbPassword = SealedSecret(db.password()).single

    val values =
        CrowdsecValues(
            auth = Auth(existingSecret = lapiSecret.name),
            // The LAPI only works as root and leaves its credentials file owned by root. The init
            // container that writes it must be root too, or it cannot overwrite it after a reboot.
            helperContainers =
                HelperContainers(
                    HelperSecurity(runAsNonRoot = false, runAsUser = 0, runAsGroup = 0)
                ),
            lapi =
                Lapi(
                    database =
                        LapiDatabase(
                            host = db.host,
                            port = db.port,
                            name = db.name,
                            user = db.username,
                            sslMode = "disable",
                            existingSecret = dbPassword.secret.name,
                            passwordKey = dbPassword.key,
                        ),
                    onlineAPI = OnlineApi(existingSecret = CENTRAL_API_CREDENTIALS),
                    // Every new Traefik pod IP registers a new bouncer; without this the old ones
                    // pile up forever.
                    config = LapiConfig(DbConfig(Flush(BouncersAutodelete(apiKey = "7d")))),
                    env = listOf(secretEnv("BOUNCER_KEY_traefik", bouncerKey.single)),
                    securityContext = withoutCapabilities,
                    podAnnotations = podScrapeAnnotations(METRICS_PORT),
                    resources =
                        Resources(
                            requests = Quantities(cpu = "100m", memory = "200Mi"),
                            limits = Quantities(cpu = "500m", memory = "500Mi"),
                        ),
                ),
            agent =
                Agent(
                    hub = Hub(listOf("crowdsecurity/traefik", "crowdsecurity/http-cve")),
                    acquisition =
                        listOf(
                            Acquisition(
                                source = "loki",
                                url = "${Loki.api.url}/",
                                query = """{namespace="system",pod=~"traefik-.*"}""",
                                labels = mapOf("type" to "traefik"),
                            )
                        ),
                    files =
                        whitelists.filesIn("parsers/s02-enrich") { it.fileName } +
                            scenarios.filesIn("scenarios") { it.fileName },
                    securityContext = withoutCapabilities,
                    podAnnotations = podScrapeAnnotations(METRICS_PORT),
                    resources =
                        Resources(
                            requests = Quantities(cpu = "100m", memory = "150Mi"),
                            limits = Quantities(cpu = "500m", memory = "300Mi"),
                        ),
                ),
        )

    HelmChart(Charts.CROWDSEC, values = values.toValues()) {
      // Only the chart's test pods talk to it; the agents' metrics are scraped from their pods.
      Without("Service", "crowdsec-agent")
      Renders(lapiService)
    }
  }
}

/** The Secret [key] as the variable [name]. */
private fun secretEnv(name: String, key: SecretKey) =
    ChartEnvVar(name, valueFrom = ValueFrom(SecretKeyRef(key.secret.name, key.key)))

/** Each definition as its own YAML file in [directory], as CrowdSec loads them. */
private fun <T : Any> List<T>.filesIn(directory: String, fileName: (T) -> String) = associate {
  "$directory/${fileName(it)}" to it.toYaml()
}
