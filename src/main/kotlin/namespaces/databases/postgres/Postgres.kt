package namespaces.databases.postgres

import dsl.AppScope
import dsl.config.get
import dsl.networking.Service
import dsl.pod.emptyDir
import dsl.pod.tcp
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.StatefulSet
import namespaces.databases.DatabaseServer
import namespaces.databases.MONITORING_ROLE
import namespaces.databases.ServerBackups
import platform.AppData
import platform.Cluster
import platform.Exporter
import platform.Namespace
import platform.NasApp
import platform.Port
import platform.StatefulProbes
import platform.Tmp
import platform.Variables
import versions.Images

object Postgres : NasApp("postgres", Namespace.DATABASES) {
  val api = service(5432)
  val server = DatabaseServer<PostgresUser>(api)

  fun login(user: PostgresUser) = server.login(user)

  override fun AppScope.declare(cluster: Cluster) {
    val admin = SealedSecret(PostgresAdminSecret.entries, clusterWide = true)

    val postgres = StatefulSet {
      Container(Images.POSTGRES) {
        Port("postgres", 5432)
        Env { Secret(admin) }
        Mounts {
          AppData("data") at "/var/lib/postgresql/data"
          // The image writes its postgresql.conf when it starts.
          emptyDir("config") at "/etc/postgresql"
          emptyDir("run") at "/var/run/postgresql"
          Tmp()
        }
        StatefulProbes(tcp())
      }
    }
    Service(api, exposing = postgres)

    Users(Images.POSTGRES, admin, api)
    ServerBackups(Images.POSTGRES) {
      Value("PGHOST", api.name)
      // libpq reads `PGPASSWORD`; the admin secret stores it as `POSTGRES_PASSWORD`.
      "PGPASSWORD" from admin[PostgresAdminSecret.POSTGRES_PASSWORD]
    }

    Exporter(Images.POSTGRES_EXPORTER, port = 9187) {
      Env {
        Variables(
            "DATA_SOURCE_URI" to "${api.endpoint}/$MONITORING_ROLE?sslmode=disable",
            "DATA_SOURCE_USER" to MONITORING_ROLE,
        )
        SealedSecret(PostgresExporterSecret.entries)
      }
    }
  }
}
