package databases.valkey

import dsl.App
import dsl.Deployment
import dsl.Namespace
import dsl.RootScope
import dsl.ServiceFor
import dsl.tcp

context(_: RootScope)
fun Valkey(image: String) =
    App("valkey", Namespace.DATABASES) {
      val deployment =
          Deployment("valkey") {
            Container("valkey", image) {
              Port("valkey", 6379)
              StatefulProbes(tcp(6379))
            }
          }
      ServiceFor(deployment)
    }
