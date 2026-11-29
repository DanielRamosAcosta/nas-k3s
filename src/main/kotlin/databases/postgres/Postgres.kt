package databases.postgres

import dsl.App
import dsl.Namespace
import dsl.RootScope
import dsl.SealedSecret
import dsl.ServiceFor
import dsl.StatefulSet
import dsl.hostPath
import dsl.tcp

context(_: RootScope)
fun Postgres(image: String) =
    App("postgres", Namespace.DATABASES) {
      val admin = SealedSecret(Secrets.admin, clusterWide = true)

      val postgres = StatefulSet {
        Container(image) {
          Port(5432)
          Env(admin)
          Mount(hostPath("/data/postgres/data"), "/var/lib/postgresql/data")
          StatefulProbes(tcp(5432))
        }
      }
      ServiceFor(postgres)

      Users(image, admin)
      Backups(image, admin)
    }
