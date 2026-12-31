package namespaces.databases.valkey

import dsl.AppScope
import dsl.config.ConfigMap
import dsl.networking.Service
import dsl.pod.emptyDir
import dsl.pod.tcp
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.Deployment
import platform.Cluster
import platform.Exporter
import platform.Namespace
import platform.NasApp
import platform.Port
import platform.RenderTemplates
import platform.StatefulProbes
import platform.Variables
import platform.at
import versions.Images

object Valkey : NasApp("valkey", Namespace.DATABASES) {
  private const val ACL_FILE = "/etc/valkey/users.acl"

  private val api = service(6379)

  operator fun get(database: ValkeyDatabase) = ValkeyConnection(api, database)

  override fun AppScope.declare(cluster: Cluster) {
    val passwords =
        SealedSecret(
            ValkeyUser.entries.associate { it.passwordVariable to it.sealedPassword },
            purpose = "users",
            clusterWide = true,
        )
    val exporterPassword = SealedSecret(ValkeyExporterSecret.entries, purpose = "exporter")
    val acl = ConfigMap("users.acl", valkeyAcl())

    val valkey = Deployment {
      val rendered =
          RenderTemplates(acl) {
            Secret(passwords)
            Secret(exporterPassword)
          }
      Container(Images.VALKEY) {
        Args("--aclfile", ACL_FILE)
        Port("valkey", 6379)
        // Its snapshots: unable to save them, it would refuse every write.
        Mounts {
          emptyDir() at "/data"
          rendered[acl] at ACL_FILE
        }
        StatefulProbes(tcp())
      }
    }
    Service(api, exposing = valkey)

    Exporter(Images.VALKEY_EXPORTER, port = 9121) {
      Env {
        Variables("REDIS_ADDR" to api.url("redis"), "REDIS_USER" to EXPORTER_USER)
        Secret(exporterPassword)
      }
    }
  }
}
