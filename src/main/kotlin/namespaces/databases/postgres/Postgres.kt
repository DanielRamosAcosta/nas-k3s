package namespaces.databases.postgres

import dsl.AppScope
import dsl.config.ConfigMap
import dsl.config.get
import dsl.config.toYaml
import dsl.networking.Service
import dsl.pod.tcp
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.StatefulSet
import namespaces.databases.DatabaseServer
import namespaces.databases.LogicalBackups
import namespaces.databases.MONITORING_ROLE
import platform.AppData
import platform.Cluster
import platform.Exporter
import platform.Namespace
import platform.NasApp
import platform.Port
import platform.StatefulProbes
import platform.Variables
import versions.Images

object Postgres : NasApp("postgres", Namespace.DATABASES) {
  private const val EXPORTER_DIR = "/etc/postgres-exporter"
  private const val QUERIES_FILE = "queries.yml"

  val api = service(5432)
  val server = DatabaseServer<PostgresUser>(api)

  fun login(user: PostgresUser) = server.login(user)

  override fun AppScope.declare(cluster: Cluster) {
    val admin = SealedSecret(PostgresAdminSecret.entries, clusterWide = true)
    val queries = ConfigMap(QUERIES_FILE, exporterQueries.toYaml())

    val postgres = StatefulSet {
      Container(Images.POSTGRES) {
        Port("postgres", 5432)
        Env { Secret(admin) }
        Mounts { AppData("data") at "/var/lib/postgresql/data" }
        StatefulProbes(tcp())
      }
    }
    Service(api, exposing = postgres)

    Users(Images.POSTGRES, admin, api)
    LogicalBackups(Images.POSTGRES) {
      Value("PGHOST", api.name)
      // libpq reads `PGPASSWORD`; the admin secret stores it as `POSTGRES_PASSWORD`.
      "PGPASSWORD" from admin[PostgresAdminSecret.POSTGRES_PASSWORD]
    }

    Exporter(Images.POSTGRES_EXPORTER, port = 9187) {
      Env {
        Variables(
            "DATA_SOURCE_URI" to "${api.endpoint}/$MONITORING_ROLE?sslmode=disable",
            "DATA_SOURCE_USER" to MONITORING_ROLE,
            "PG_EXPORTER_EXTEND_QUERY_PATH" to "$EXPORTER_DIR/$QUERIES_FILE",
        )
        SealedSecret(PostgresExporterSecret.entries)
      }
      Mounts { queries at EXPORTER_DIR }
    }
  }
}
