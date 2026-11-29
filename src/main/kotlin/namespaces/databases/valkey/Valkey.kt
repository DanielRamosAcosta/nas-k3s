package namespaces.databases.valkey

import dsl.App
import dsl.Namespace
import dsl.RootScope
import dsl.networking.ServiceFor
import dsl.pod.tcp
import dsl.workloads.Deployment

context(_: RootScope)
fun Valkey(image: String) =
    App("valkey", Namespace.DATABASES) {
      val deployment = Deployment {
        Container(image) {
          Port("valkey", 6379)
          StatefulProbes(tcp())
        }
      }
      ServiceFor(deployment)
    }
