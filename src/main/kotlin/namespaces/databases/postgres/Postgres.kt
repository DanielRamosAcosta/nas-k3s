package namespaces.databases.postgres

import dsl.App
import dsl.RootScope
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

      Users(image, admin)
      Backups(image, admin)

      Exporter(exporterImage, port = 9187) {
        Env {
          Variables(
              "DATA_SOURCE_URI" to
                  "${service.host}:${service.port}/$MONITORING_ROLE?sslmode=disable",
              "DATA_SOURCE_USER" to MONITORING_ROLE,
              "PG_EXPORTER_EXTEND_QUERY_PATH" to "$EXPORTER_DIR/postgres-queries.yml",
          )
          SealedSecret(PostgresExporterSecret.entries)
        }
        Mounts { File("postgres-queries.yml", EXPORTER_DIR) }
      }

      DatabaseServer(service)
    }
