package namespaces.databases.valkey

import dsl.AppScope
import dsl.networking.Service
import dsl.pod.emptyDir
import dsl.pod.tcp
import dsl.workloads.Deployment
import platform.Cluster
import platform.Exporter
import platform.Namespace
import platform.NasApp
import platform.Port
import platform.StatefulProbes
import platform.Variables
import versions.Images

object Valkey : NasApp("valkey", Namespace.DATABASES) {
  private val api = service(6379)

  operator fun get(database: ValkeyDatabase) = ValkeyConnection(api, database)

  override fun AppScope.declare(cluster: Cluster) {
    val valkey = Deployment {
      Container(Images.VALKEY) {
        Port("valkey", 6379)
        // Its snapshots: unable to save them, it would refuse every write.
        Mounts { emptyDir() at "/data" }
        StatefulProbes(tcp())
      }
    }
    Service(api, exposing = valkey)

    Exporter(Images.VALKEY_EXPORTER, port = 9121) {
      Env { Variables("REDIS_ADDR" to api.url("redis")) }
    }
  }
}
