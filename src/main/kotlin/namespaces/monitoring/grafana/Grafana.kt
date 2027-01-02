package namespaces.monitoring.grafana

import dsl.AppScope
import dsl.config.ConfigMap
import dsl.config.toYaml
import dsl.networking.Reaches
import dsl.networking.Service
import dsl.pod.Gi
import dsl.pod.Memory
import dsl.pod.Mi
import dsl.pod.emptyDir
import dsl.pod.http
import dsl.prometheus.Scrape
import dsl.sealedsecrets.SealedSecret
import dsl.traefik.PublishedPaths
import dsl.workloads.Deployment
import namespaces.auth.authelia.ADMINS_GROUP
import namespaces.auth.authelia.Authelia
import namespaces.auth.authelia.ClaimsPolicy
import namespaces.auth.authelia.OidcClient
import namespaces.auth.authelia.OidcClientCredential
import namespaces.auth.authelia.SsoApp
import namespaces.auth.authelia.UsesSso
import namespaces.auth.authelia.sealed
import namespaces.databases.postgres.Postgres
import namespaces.databases.postgres.PostgresUser
import namespaces.monitoring.loki.Loki
import namespaces.monitoring.victoriametrics.VictoriaMetrics
import namespaces.system.smtprelay.SmtpRelay
import platform.Cluster
import platform.IngressRoute
import platform.Internet
import platform.Namespace
import platform.NasApp
import platform.Port
import platform.PublicHost
import platform.StandardProbes
import platform.Variables
import versions.Images

private const val DATASOURCES_DIR = "/etc/grafana/provisioning/datasources"

object Grafana : NasApp("grafana", Namespace.MONITORING), UsesSso {
  private val host = PublicHost("grafana")
  private val scopes = listOf("openid", "profile", "email", "groups")
  private val api = service(3000)

  private val oidcClient =
      OidcClient(
          app = SsoApp.GRAFANA,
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

  override val oidcClients = listOf(oidcClient)

  override fun AppScope.declare(cluster: Cluster) {
    val db = Postgres.login(PostgresUser.GRAFANA)
    val dbPassword = SealedSecret(db.password())
    val sso = Authelia.provider
    val mail = SmtpRelay.mailer
    val datasources = DatasourceFiles()
    val grafana = Deployment {
      Reaches(db, Loki.api, VictoriaMetrics.api, mail, Internet.https)
      Container(Images.GRAFANA) {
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
              "GF_AUTH_GENERIC_OAUTH_CLIENT_ID" to oidcClient.clientId,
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
          "GF_DATABASE_PASSWORD" from dbPassword
        }
        Mounts {
          datasources.forEach { it at DATASOURCES_DIR }
          emptyDir() at "/var/lib/grafana"
          emptyDir() at "/tmp"
        }
        Memory(typical = 256.Mi, max = 2.Gi)
        StandardProbes(http("/api/health"))
      }
    }
    Service(api, exposing = grafana)
    IngressRoute(api, at = host, paths = PublishedPaths.allExcept("/metrics"))
  }
}

context(_: AppScope)
private fun DatasourceFiles() =
    listOf(
        ConfigMap(
            "loki.yaml",
            datasources(
                    Datasource(
                        name = "Loki",
                        type = "loki",
                        url = Loki.api.url,
                        isDefault = true,
                        jsonData = JsonData(timeout = 60),
                    )
                )
                .toYaml(),
        ),
        ConfigMap(
            "victoriametrics.yaml",
            datasources(
                    Datasource(
                        name = "VictoriaMetrics",
                        type = "victoriametrics-metrics-datasource",
                        url = VictoriaMetrics.api.url,
                        jsonData = JsonData(timeout = 60),
                    )
                )
                .toYaml(),
        ),
    )

private fun datasources(datasource: Datasource) =
    Datasources(apiVersion = 1, prune = true, datasources = listOf(datasource))
