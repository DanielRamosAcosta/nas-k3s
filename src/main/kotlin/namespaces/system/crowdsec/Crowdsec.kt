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

  private val lapiService = ServiceRef("crowdsec-service", 8080, namespace.value)
  private val bouncerKey = sealedSecret(CrowdsecBouncerKey.entries, purpose = "bouncer-key")
  val lapi = CrowdsecLapi(lapiService, bouncerKey)

  override fun AppScope.declare(cluster: Cluster) {
    val db = Postgres.login(PostgresUser.CROWDSEC)
    val watched = cluster.all<WatchedByCrowdsec>()
    val whitelists = watched.flatMap { it.whitelists }.sortedBy { it.name }
    val scenarios = watched.flatMap { it.scenarios }.sortedBy { it.name }
    // Without it the chart renders the LAPI secrets with random values on every synth (its lookup
    // of the live Secret cannot reach the cluster), publishing them and restarting the LAPI.
    val lapiSecret = SealedSecret(CrowdsecLapiSecret.entries, purpose = "lapi")
    val console = SealedSecret(CrowdsecConsoleSecret.entries, purpose = "console")
    val bouncerKey = SealedSecret(bouncerKey)
    val dbPassword = secretEnv("DB_PASSWORD", SealedSecret(db.password()).single)

    val values =
        CrowdsecValues(
            secrets = ChartSecrets(ExternalSecret(lapiSecret.name)),
            config =
                ChartConfig(
                    configYamlLocal =
                        crowdsecConfig(db, passwordVariable = dbPassword.name).toYaml(),
                    parsers = Parsers(s02Enrich = whitelists.byFileName { it.fileName }),
                    scenarios = scenarios.byFileName { it.fileName },
                ),
            lapi =
                Lapi(
                    podAnnotations = podScrapeAnnotations(METRICS_PORT),
                    persistentVolume =
                        LapiPersistentVolumes(data = Toggle(false), config = Toggle(false)),
                    storeCAPICredentialsInSecret = true,
                    storeLAPICscliCredentialsInSecret = true,
                    env =
                        listOf(
                            dbPassword,
                            ChartEnvVar("ENROLL_INSTANCE_NAME", value = "nas-k3s"),
                            secretEnv("ENROLL_KEY", console.single),
                            secretEnv("BOUNCER_KEY_traefik", bouncerKey.single),
                        ),
                    resources =
                        Resources(
                            requests = Quantities(cpu = "100m", memory = "200Mi"),
                            limits = Quantities(cpu = "500m", memory = "500Mi"),
                        ),
                ),
            agent =
                Agent(
                    podAnnotations = podScrapeAnnotations(METRICS_PORT),
                    additionalAcquisition =
                        listOf(
                            Acquisition(
                                source = "loki",
                                url = "${Loki.api.url}/",
                                query = """{namespace="system",pod=~"traefik-.*"}""",
                                labels = mapOf("type" to "traefik"),
                            )
                        ),
                    env =
                        listOf(
                            ChartEnvVar(
                                "COLLECTIONS",
                                value = "crowdsecurity/traefik crowdsecurity/http-cve",
                            )
                        ),
                    resources =
                        Resources(
                            requests = Quantities(cpu = "100m", memory = "150Mi"),
                            limits = Quantities(cpu = "500m", memory = "300Mi"),
                        ),
                ),
        )

    HelmChart(Charts.CROWDSEC, values = values.toValues()) {
      // Only the chart's test pods talk to it; the agents' metrics are scraped from their pods.
      Without("Service", "crowdsec-agent-service")
      Renders(lapiService)
    }
  }
}

/** The Secret [key] as the variable [name]. */
private fun secretEnv(name: String, key: SecretKey) =
    ChartEnvVar(name, valueFrom = ValueFrom(SecretKeyRef(key.secret.name, key.key)))

/** Each definition as its own YAML file, as CrowdSec loads them. */
private fun <T : Any> List<T>.byFileName(fileName: (T) -> String) = associate {
  fileName(it) to it.toYaml()
}
