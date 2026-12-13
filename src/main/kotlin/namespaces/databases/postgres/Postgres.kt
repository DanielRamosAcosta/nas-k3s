package namespaces.databases.postgres

import dsl.App
import dsl.RootScope
import dsl.config.toYaml
import dsl.networking.Service
import dsl.pod.tcp
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.StatefulSet
import namespaces.databases.DatabaseServer
import namespaces.databases.MONITORING_ROLE
import platform.App
import platform.AppData
import platform.Exporter
import platform.Namespace
import platform.Port
import platform.StatefulProbes
import platform.Variables

private const val EXPORTER_DIR = "/etc/postgres-exporter"
private const val QUERIES_FILE = "postgres-queries.yml"

context(_: RootScope)
fun Postgres(image: String, exporterImage: String): DatabaseServer<PostgresUser> =
    App("postgres", Namespace.DATABASES) {
      val admin = SealedSecret(PostgresAdminSecret.entries, clusterWide = true)

      val postgres = StatefulSet {
        Container(image) {
          Port("postgres", 5432)
          Env { Secret(admin) }
          Mounts { AppData("data", at = "/var/lib/postgresql/data") }
          StatefulProbes(tcp())
        }
      }
      val service = Service.exposing(postgres)

      Users(image, admin, service)
      Backups(image, admin, service)

      Exporter(exporterImage, port = 9187) {
        Env {
          Variables(
              "DATA_SOURCE_URI" to
                  "${service.host}:${service.port}/$MONITORING_ROLE?sslmode=disable",
              "DATA_SOURCE_USER" to MONITORING_ROLE,
              "PG_EXPORTER_EXTEND_QUERY_PATH" to "$EXPORTER_DIR/$QUERIES_FILE",
          )
          SealedSecret(PostgresExporterSecret.entries)
        }
        Mounts { File(QUERIES_FILE, EXPORTER_DIR, toYaml(exporterQueries)) }
      }

      DatabaseServer(service)
    }
