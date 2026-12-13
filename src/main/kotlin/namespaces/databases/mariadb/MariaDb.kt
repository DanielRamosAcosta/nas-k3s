package namespaces.databases.mariadb

import dsl.App
import dsl.RootScope
import dsl.networking.Service
import dsl.pod.exec
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.StatefulSet
import namespaces.databases.CreateMonitoringUserJob
import namespaces.databases.CreateUserJobs
import namespaces.databases.DatabaseServer
import platform.App
import platform.AppData
import platform.Exporter
import platform.Namespace
import platform.Port
import platform.StatefulProbes
import platform.Timezone

private const val EXPORTER_DIR = "/etc/mysqld-exporter"

context(_: RootScope)
fun MariaDb(image: String, exporterImage: String): DatabaseServer<MariaDbUser> =
    App("mariadb", Namespace.DATABASES) {
      val admin = SealedSecret(MariaDbAdminSecret.entries, clusterWide = true)

      val mariadb = StatefulSet {
        Container(image) {
          Port("mariadb", 3306)
          Env {
            Value("PUID", 1000)
            Value("PGID", 1000)
            Secret(admin)
            Timezone()
          }
          Mounts { AppData("data", at = "/config") }
          // A TCP probe opens and drops 3306 without a handshake every 10s; MariaDB counts each one
          // as a connection error and ends up blocking the node's own IP (max_connect_errors).
          StatefulProbes(exec("mariadb-admin", "ping", "--silent"))
        }
      }
      val service = Service.exposing(mariadb)

      CreateUserJobs(MariaDbUser.entries, image, admin, "MYSQL_HOST", service)
      CreateMonitoringUserJob(image, admin, MariaDbMonitoringSecret.entries, "MYSQL_HOST", service)

      val myCnf = SealedSecret(MariaDbExporterMyCnf.entries, purpose = "exporter-my-cnf")
      Exporter(exporterImage, port = 9104) {
        Args("--config.my-cnf=$EXPORTER_DIR/my.cnf")
        Mounts { File(myCnf, EXPORTER_DIR) }
      }

      DatabaseServer(service)
    }
