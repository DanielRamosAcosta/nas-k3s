package namespaces.arr

import dsl.AppScope
import dsl.networking.Reaches
import dsl.networking.Service
import dsl.pod.Gi
import dsl.pod.Memory
import dsl.pod.Mi
import dsl.pod.PodScope
import dsl.pod.http
import dsl.sealedsecrets.SealedKey
import dsl.sealedsecrets.SealedSecret
import dsl.sealedsecrets.SharedSealedEntry
import dsl.workloads.Deployment
import io.fabric8.kubernetes.api.model.Quantity
import namespaces.arr.laligaproxy.LaligaProxy
import namespaces.databases.postgres.Postgres
import namespaces.databases.postgres.PostgresUser
import platform.AppData
import platform.Cluster
import platform.GroupWritableCommand
import platform.MediaLibrary
import platform.Namespace
import platform.NasApp
import platform.Port
import platform.ShareMedia
import platform.StandardProbes
import platform.Timezone
import platform.Tmp
import platform.Variables

abstract class Servarr(
    name: String,
    private val image: String,
    private val port: Int,
    private val database: PostgresUser,
    apiKey: SealedKey,
    private val library: String? = null,
    private val maxMemory: Quantity = 1.Gi,
) : NasApp(name, Namespace.ARR) {
  val api = service(port)
  val apiKey =
      SharedSealedEntry(
          apiKey.key,
          apiKey.ciphertext,
          purpose = "$name-api-key",
          clusterWide = true,
      )

  private val allowedHosts =
      with(api) { listOf(name, "$name.$namespace", "$name.$namespace.svc", host).joinToString(",") }

  protected open fun AppScope.extra(): PodScope.() -> Unit = {}

  final override fun AppScope.declare(cluster: Cluster) {
    val extra = extra()
    val prefix = name.uppercase()
    val ownApiKey = SealedSecret(apiKey, purpose = "api-key")
    val db = Postgres.login(database)
    val (mainDb, logDb) = db.databases
    val dbPassword = SealedSecret(db.password())
    val postgres = "${prefix}__POSTGRES"
    val servarr = Deployment {
      // Set as the proxy in the settings of each one, which live in its database.
      Reaches(LaligaProxy.proxy)
      Reaches(db)
      extra()
      if (library != null) ShareMedia()
      Container(image) {
        Port(port)
        GroupWritableCommand(
            "/app/bin/${name.replaceFirstChar(Char::uppercase)} --nobrowser --data=/config"
        )
        Env {
          Variables(
              "${prefix}__LOG__CONSOLEFORMAT" to "Clef",
              "${prefix}__AUTH__METHOD" to "Forms",
              "${prefix}__AUTH__REQUIRED" to "DisabledForLocalAddresses",
              "${prefix}__SERVER__ALLOWEDHOSTS" to allowedHosts,
              "${postgres}__HOST" to db.host,
              "${postgres}__PORT" to db.port,
              "${postgres}__USER" to db.username,
              "${postgres}__MAINDB" to mainDb,
              "${postgres}__LOGDB" to logDb,
          )
          "${prefix}__AUTH__APIKEY" from ownApiKey
          "${postgres}__PASSWORD" from dbPassword
          Timezone()
        }
        Mounts {
          AppData() at "/config"
          Tmp()
          // Deluge mounts its downloads at the very same path, so imports are hardlinks.
          if (library != null) MediaLibrary(library) at "/data/$library"
        }
        Memory(typical = 256.Mi, max = maxMemory)
        // Allowed Hosts rejects the kubelet's probes, which arrive with the pod IP as Host.
        StandardProbes(http("/ping", host = "localhost"))
      }
    }
    Service(api, exposing = servarr)
  }
}
