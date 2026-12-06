package namespaces.databases.mariadb

import dsl.App
import dsl.Namespace
import dsl.RootScope
import dsl.config.SealedSecret
import dsl.networking.ServiceFor
import dsl.networking.ServiceRef
import dsl.pod.tcp
import dsl.workloads.Exporter
import dsl.workloads.StatefulSet
import namespaces.databases.CreateMonitoringUserJob
import namespaces.databases.CreateUserJobs

private const val EXPORTER_DIR = "/etc/mysqld-exporter"

context(_: RootScope)
fun MariaDb(image: String, exporterImage: String): ServiceRef =
    App("mariadb", Namespace.DATABASES) {
      val admin = SealedSecret(Secrets.admin, clusterWide = true)

      val mariadb = StatefulSet {
        Container(image) {
          Port("mariadb", 3306)
          Env {
            Value("PUID", 1000)
            Value("PGID", 1000)
            Secret(admin)
            Timezone()
          }
          Mounts { HostPath("/data/mariadb/data", at = "/config") }
          StatefulProbes(tcp())
        }
      }
      val service = ServiceFor(mariadb)

      CreateUserJobs(MariaDbUser.entries, image, admin)
      CreateMonitoringUserJob(image, admin, Secrets.monitoring)

      val myCnf = SealedSecret("exporter-my-cnf", Secrets.exporterMyCnf)
      Exporter(exporterImage, port = 9104) {
        Args("--config.my-cnf=$EXPORTER_DIR/my.cnf")
        Mounts { File(myCnf, EXPORTER_DIR) }
      }

      service
    }
