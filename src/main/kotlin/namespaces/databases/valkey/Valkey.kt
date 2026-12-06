package namespaces.databases.valkey

import dsl.App
import dsl.Namespace
import dsl.RootScope
import dsl.networking.ServiceFor
import dsl.networking.ServiceRef
import dsl.pod.tcp
import dsl.workloads.Deployment
import dsl.workloads.Exporter

context(_: RootScope)
fun Valkey(image: String, exporterImage: String): ServiceRef =
    App("valkey", Namespace.DATABASES) {
      val deployment = Deployment {
        Container(image) {
          Port("valkey", 6379)
          StatefulProbes(tcp())
        }
      }
      val valkey = ServiceFor(deployment)

      Exporter(exporterImage, port = 9121) {
        Env { ConfigMap("REDIS_ADDR" to valkey.url("redis")) }
      }

      valkey
    }
