package namespaces.databases.valkey

import dsl.App
import dsl.RootScope
import dsl.config.ConfigMap
import dsl.networking.Service
import dsl.networking.ServiceRef
import dsl.pod.tcp
import dsl.workloads.Deployment
import platform.App
import platform.ConfigMap
import platform.Exporter
import platform.Namespace
import platform.Port
import platform.StatefulProbes

context(_: RootScope)
fun Valkey(image: String, exporterImage: String): ServiceRef =
    App("valkey", Namespace.DATABASES) {
      val deployment = Deployment {
        Container(image) {
          Port("valkey", 6379)
          StatefulProbes(tcp())
        }
      }
      val valkey = Service.exposing(deployment)

      Exporter(exporterImage, port = 9121) {
        Env { ConfigMap("REDIS_ADDR" to valkey.clusterUrl("redis")) }
      }

      valkey
    }
