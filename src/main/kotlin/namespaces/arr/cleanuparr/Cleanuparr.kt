package namespaces.arr.cleanuparr

import dsl.AppScope
import dsl.networking.Service
import dsl.pod.http
import dsl.workloads.Deployment
import platform.AppData
import platform.Cluster
import platform.MediaOwner
import platform.Namespace
import platform.NasApp
import platform.Port
import platform.StandardProbes
import platform.Timezone
import platform.Variables
import versions.Images

/**
 * Takes the downloads that never finish out of Deluge and the *arr queues: it strikes the stalled,
 * slow and failed ones and, past the limit, removes them, blocklists the release and searches for
 * another. Its connections to the *arr apps and Deluge, and its rules, live in its SQLite database
 * under `/config`, set through its UI or API: none of it can be declared here. Reference:
 * https://cleanuparr.github.io/docs
 */
object Cleanuparr : NasApp("cleanuparr", Namespace.ARR) {
  private val api = service(11011)

  override fun AppScope.declare(cluster: Cluster) {
    val cleanuparr = Deployment {
      Container(Images.CLEANUPARR) {
        Port(11011)
        Env {
          Variables(*MediaOwner.linuxServerEnv)
          Timezone()
        }
        Mounts { AppData() at "/config" }
        StandardProbes(http("/health"))
      }
    }
    Service(api, exposing = cleanuparr)
  }
}
