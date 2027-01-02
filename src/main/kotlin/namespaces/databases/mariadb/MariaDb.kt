package namespaces.databases.mariadb

import dsl.AppScope
import dsl.config.get
import dsl.networking.Reaches
import dsl.networking.Service
import dsl.pod.Memory
import dsl.pod.Mi
import dsl.pod.emptyDir
import dsl.pod.exec
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.StatefulSet
import namespaces.databases.CreateMonitoringUserJob
import namespaces.databases.CreateUserJobs
import namespaces.databases.DatabaseServer
import namespaces.databases.ServerBackups
import platform.AppData
import platform.Cluster
import platform.Exporter
import platform.Namespace
import platform.NasApp
import platform.Port
import platform.StatefulProbes
import platform.Timezone
import platform.Tmp
import versions.Images

object MariaDb : NasApp("mariadb", Namespace.DATABASES) {
  private const val EXPORTER_DIR = "/etc/mysqld-exporter"

  val api = service(3306)
  val server = DatabaseServer<MariaDbUser>(api)

  fun login(user: MariaDbUser) = server.login(user)

  override fun AppScope.declare(cluster: Cluster) {
    val admin = SealedSecret(MariaDbAdminSecret.entries, clusterWide = true)

    val mariadb = StatefulSet {
      Container(Images.MARIADB) {
        Port("mariadb", 3306)
        // The server itself: the image's supervisor only starts as root. It also created the first
        // databases, so an empty data directory needs that done by hand.
        Command(
            "mariadbd",
            "--defaults-extra-file=/config/custom.cnf",
            "--datadir=/config/databases",
            "--skip-networking=OFF",
        )
        Env { Timezone() }
        Mounts {
          AppData("data") at "/config"
          emptyDir("run") at "/run/mysqld"
          Tmp()
        }
        // A TCP probe opens and drops 3306 without a handshake every 10s; MariaDB counts each one
        Memory(typical = 128.Mi, max = 512.Mi)
        // as a connection error and ends up blocking the node's own IP (max_connect_errors).
        StatefulProbes(exec("mariadb-admin", "ping", "--silent"))
      }
    }
    Service(api, exposing = mariadb)

    CreateUserJobs(MariaDbUser.entries, Images.MARIADB, admin, "MYSQL_HOST", api)
    CreateMonitoringUserJob(
        Images.MARIADB,
        admin,
        MariaDbMonitoringSecret.entries,
        "MYSQL_HOST",
        api,
    )

    ServerBackups(Images.MARIADB, api) {
      Value("MYSQL_HOST", api.name)
      "MYSQL_PWD" from admin[MariaDbAdminSecret.MYSQL_ROOT_PASSWORD]
    }

    val myCnf = SealedSecret(MariaDbExporterMyCnf.entries, purpose = "exporter-my-cnf")
    Exporter(Images.MARIADB_EXPORTER, port = 9104, pod = { Reaches(api) }) {
      Args("--config.my-cnf=$EXPORTER_DIR/my.cnf")
      Mounts { myCnf at EXPORTER_DIR }
    }
  }
}
