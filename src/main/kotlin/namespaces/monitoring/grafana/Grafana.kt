package namespaces.monitoring.grafana

import dsl.RootScope
import dsl.config.toYaml
import dsl.networking.Service
import dsl.networking.ServiceRef
import dsl.pod.http
import dsl.prometheus.Scrape
import dsl.sealedsecrets.SealedSecret
import dsl.traefik.IngressRoute
import dsl.workloads.Deployment
import namespaces.auth.authelia.ADMINS_GROUP
import namespaces.auth.authelia.ClaimsPolicy
import namespaces.auth.authelia.OidcClient
import namespaces.auth.authelia.OidcClientCredential
import namespaces.auth.authelia.OidcProvider
import namespaces.auth.authelia.sealed
import namespaces.databases.DatabasePassword
import namespaces.databases.DatabaseServer
import namespaces.databases.postgres.PostgresUser
import namespaces.system.smtprelay.Mailer
import platform.App
import platform.Namespace
import platform.Port
import platform.PublicHost
import platform.StandardProbes
import platform.Variables
import platform.publishing

private const val DATASOURCES_DIR = "/etc/grafana/provisioning/datasources"

private val host = PublicHost("grafana")

private val scopes = listOf("openid", "profile", "email", "groups")

val GrafanaOidcClient =
    OidcClient(
        clientId = sealed(OidcClientCredential.GRAFANA_CLIENT_ID),
        clientName = "Grafana",
        clientSecret = sealed(OidcClientCredential.GRAFANA_CLIENT_SECRET_DIGEST),
        claimsPolicy =
            ClaimsPolicy(
                "grafana",
                idToken = listOf("email", "name", "groups", "preferred_username"),
            ),
        consentMode = "implicit",
        requirePkce = true,
        pkceChallengeMethod = "S256",
        redirectUris = host.urls("/login/generic_oauth"),
        scopes = scopes,
    )

/** Dashboards and alerts over the metrics of [metrics] and the logs of [logs]. */
context(_: RootScope)
fun Grafana(
    image: String,
    database: DatabaseServer<PostgresUser>,
    sso: OidcProvider,
    mail: Mailer,
    logs: ServiceRef,
    metrics: ServiceRef,
) =
    App("grafana", Namespace.MONITORING) {
      val db = database.login(PostgresUser.GRAFANA)
      val grafana = Deployment {
        Container(image) {
          Port(3000)
          Scrape(3000)
          Env {
            Variables(
                "GF_SERVER_ROOT_URL" to host.url,
                "GF_DATABASE_TYPE" to "postgres",
                "GF_DATABASE_HOST" to "${db.host}:${db.port}",
                "GF_DATABASE_USER" to db.username,
                "GF_AUTH_DISABLE_LOGIN_FORM" to true,
                "GF_AUTH_GENERIC_OAUTH_ENABLED" to true,
                "GF_AUTH_GENERIC_OAUTH_NAME" to "Authelia",
                "GF_AUTH_GENERIC_OAUTH_SCOPES" to scopes.joinToString(" "),
                "GF_AUTH_GENERIC_OAUTH_AUTH_URL" to sso.authorizationUrl,
                "GF_AUTH_GENERIC_OAUTH_TOKEN_URL" to sso.tokenUrl,
                "GF_AUTH_GENERIC_OAUTH_API_URL" to sso.userinfoUrl,
                "GF_AUTH_GENERIC_OAUTH_LOGIN_ATTRIBUTE_PATH" to "preferred_username",
                "GF_AUTH_GENERIC_OAUTH_GROUPS_ATTRIBUTE_PATH" to "groups",
                "GF_AUTH_GENERIC_OAUTH_NAME_ATTRIBUTE_PATH" to "name",
                "GF_AUTH_GENERIC_OAUTH_USE_PKCE" to true,
                "GF_AUTH_GENERIC_OAUTH_ROLE_ATTRIBUTE_PATH" to
                    "contains(groups[*], '$ADMINS_GROUP') && 'Admin' || 'Viewer'",
                "GF_AUTH_GENERIC_OAUTH_ROLE_ATTRIBUTE_STRICT" to true,
                "GF_SMTP_ENABLED" to true,
                "GF_SMTP_HOST" to "${mail.host}:${mail.port}",
                "GF_SMTP_FROM_ADDRESS" to mail.address,
                "GF_SMTP_FROM_NAME" to mail.name,
                "GF_LOG_MODE" to "console",
                "GF_LOG_CONSOLE_FORMAT" to "json",
                "GF_PLUGINS_PREINSTALL_SYNC" to "victoriametrics-metrics-datasource@1.0.3",
            )
            SealedSecret(GrafanaSecret.entries)
            DatabasePassword("GF_DATABASE_PASSWORD", db)
          }
          Mounts {
            File(
                "loki.yaml",
                DATASOURCES_DIR,
                toYaml(
                    datasources(
                        Datasource(
                            name = "Loki",
                            type = "loki",
                            url = logs.clusterUrl(),
                            isDefault = true,
                            jsonData = JsonData(timeout = 60),
                        )
                    )
                ),
            )
            File(
                "victoriametrics.yaml",
                DATASOURCES_DIR,
                toYaml(
                    datasources(
                        Datasource(
                            name = "VictoriaMetrics",
                            type = "victoriametrics-metrics-datasource",
                            url = metrics.clusterUrl(),
                            jsonData = JsonData(timeout = 60),
                        )
                    )
                ),
            )
          }
          StandardProbes(http("/api/health"))
        }
      }
      IngressRoute.publishing(Service.exposing(grafana), at = host)
    }

private fun datasources(datasource: Datasource) =
    Datasources(apiVersion = 1, prune = true, datasources = listOf(datasource))
