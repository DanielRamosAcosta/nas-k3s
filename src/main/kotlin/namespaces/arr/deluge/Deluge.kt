package namespaces.arr.deluge

import dsl.App
import dsl.RootScope
import dsl.config.ConfigMap
import dsl.networking.Service
import dsl.networking.ServiceRef
import dsl.pod.http
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.Deployment
import platform.App
import platform.ConfigMap
import platform.Exporter
import platform.MediaLibrary
import platform.MediaOwner
import platform.Namespace
import platform.Port
import platform.StandardProbes
import platform.Timezone

private const val PEER_PORT = 58946

context(_: RootScope)
fun Deluge(image: String, exporterImage: String): ServiceRef =
    App("deluge", Namespace.ARR) {
      val deluge = Deployment {
        Container(image) {
          Port(8112)
          Port("daemon", 58846)
          Port("peer-tcp", PEER_PORT)
          Port("peer-udp", PEER_PORT, udp = true)
          Env {
            ConfigMap(*MediaOwner.linuxServerEnv, "DELUGE_LOGLEVEL" to "info")
            Timezone()
          }
          Mounts {
            // TODO [[Reorganizar el almacenamiento de data y cold-data]]: AppData(at = "/config")
            HostPath("/data/arr/deluge", at = "/config")
            // The *arr apps mount the very same library at the very same path: hardlinked imports.
            MediaLibrary(at = "/data")
          }
          StandardProbes(http("/"))
        }
      }
      val service = Service.exposing(deluge)

      Exporter(exporterImage, port = 8011) {
        Env {
          ConfigMap("DELUGE_URL" to service.clusterUrl())
          SealedSecret(Secrets.exporter, purpose = "exporter")
        }
      }

      service
    }
