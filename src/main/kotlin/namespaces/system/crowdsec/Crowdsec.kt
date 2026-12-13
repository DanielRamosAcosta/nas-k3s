package namespaces.system.crowdsec

import dsl.RootScope
import dsl.config.Naming
import dsl.config.SecretRef
import dsl.config.toValues
import dsl.config.toYaml
import dsl.helm.HelmChart
import dsl.prometheus.podScrapeAnnotations
import dsl.sealedsecrets.SealedSecret
import namespaces.databases.DatabaseServer
import namespaces.databases.PasswordSecret
import namespaces.databases.postgres.PostgresUser
import platform.App
import platform.Namespace

private const val METRICS_PORT = 6060

/**
 * Detects attacks in Traefik's logs and bans their IPs: the agents read the logs, the LAPI keeps
 * the decisions and serves them to the bouncers.
 */
context(_: RootScope)
fun Crowdsec(
    chartVersion: String,
    database: DatabaseServer<PostgresUser>,
    whitelists: List<Whitelist>,
    scenarios: List<LeakyScenario>,
): CrowdsecLapi =
    App("crowdsec", Namespace.SYSTEM) {
      val db = database.login(PostgresUser.CROWDSEC)
      // Without it the chart renders the LAPI secrets with random values on every synth (its lookup
      // of the live Secret cannot reach the cluster), publishing them and restarting the LAPI.
      val lapiSecret = SealedSecret(CrowdsecLapiSecret.entries, purpose = "lapi")
      val console = SealedSecret(CrowdsecConsoleSecret.entries, purpose = "console")
      val bouncerKey = SealedSecret(CrowdsecBouncerKey.entries, purpose = "bouncer-key")
      val dbPassword = secretEnv("DB_PASSWORD", db.PasswordSecret(key = "USER_PASSWORD"))

      val values =
          CrowdsecValues(
              secrets = ChartSecrets(ExternalSecret(lapiSecret.name)),
              config =
                  ChartConfig(
                      configYamlLocal =
                          toYaml(
                              crowdsecConfig(db, passwordVariable = dbPassword.name),
                              Naming.SNAKE_CASE,
                          ),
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
                              secretEnv("ENROLL_KEY", console),
                              secretEnv("BOUNCER_KEY_traefik", bouncerKey),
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
                                  // TODO: Loki's ServiceRef once it is ported.
                                  url = "http://loki.monitoring.svc.cluster.local:3100/",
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

      HelmChart(
          repo = "https://crowdsecurity.github.io/helm-charts",
          chart = "crowdsec",
          version = chartVersion,
          values = toValues(values),
      ) {
        // Only the chart's test pods talk to it; the agents' metrics are scraped from their pods.
        Without("Service", "crowdsec-agent-service")
        CrowdsecLapi(Service("crowdsec-service", port = 8080))
      }
    }

/** The single key of [secret] as the variable [name]. */
private fun secretEnv(name: String, secret: SecretRef) =
    ChartEnvVar(name, valueFrom = ValueFrom(SecretKeyRef(secret.name, secret.keys.single())))

/** Each definition as its own YAML file, as CrowdSec loads them. */
private fun <T : Any> List<T>.byFileName(fileName: (T) -> String) = associate {
  fileName(it) to toYaml(it)
}
