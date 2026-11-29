package databases.postgres

import dsl.App
import dsl.Namespace
import dsl.RootScope
import dsl.SealedSecret
import dsl.ServiceFor
import dsl.StatefulSet
import dsl.tcp

const val POSTGRES_HOST = "postgres.databases.svc.cluster.local"
const val POSTGRES_PORT = 5432

context(_: RootScope)
fun Postgres(image: String) =
    App("postgres", Namespace.DATABASES) {
      val admin = SealedSecret(Secrets.admin, clusterWide = true)

      val postgres = StatefulSet {
        Container(image) {
          Port("postgres", POSTGRES_PORT)
          Env { Secret(admin) }
          Mounts { HostPath("/data/postgres/data", at = "/var/lib/postgresql/data") }
          StatefulProbes(tcp(POSTGRES_PORT))
        }
      }
      ServiceFor(postgres)

      Users(image, admin)
      Backups(image, admin)
    }
