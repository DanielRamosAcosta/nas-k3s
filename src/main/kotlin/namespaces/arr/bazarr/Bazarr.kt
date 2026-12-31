package namespaces.arr.bazarr

import dsl.AppScope
import dsl.networking.Service
import dsl.pod.http
import dsl.sealedsecrets.SealedSecret
import dsl.workloads.Deployment
import namespaces.arr.MediaServarr
import namespaces.arr.radarr.Radarr
import namespaces.arr.sonarr.Sonarr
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
import versions.Images

/**
 * Downloads the subtitles missing in what Radarr and Sonarr manage. Its settings live in
 * `config.yaml`, which it rewrites itself; Dynaconf lays `DYNACONF_<SECTION>__<KEY>` variables over
 * it on every start, so these are declared here. Languages profiles live in its database and are
 * set through its API. Reference: https://wiki.bazarr.media
 */
object Bazarr : NasApp("bazarr", Namespace.ARR) {
  private val api = service(6767)
  private val servarrs = listOf(Radarr, Sonarr)

  /** «Español», Spanish and English, created through the API: it lives in Bazarr's database. */
  private const val LANGUAGES_PROFILE_ID = 1

  override fun AppScope.declare(cluster: Cluster) {
    val apiKeys = servarrs.associateWith { SealedSecret(it.apiKey) }
    val db = Postgres.login(PostgresUser.BAZARR)
    val dbPassword = SealedSecret(db.password())
    val bazarr = Deployment {
      ShareMedia()
      Container(Images.BAZARR) {
        Port(6767)
        GroupWritableCommand("python3 /app/bin/bazarr.py --no-update --config /config --port 6767")
        Env {
          Variables(
              "DYNACONF_GENERAL__ENABLED_PROVIDERS" to list("opensubtitlescom"),
              "DYNACONF_GENERAL__ALLOWED_HOSTS" to list("localhost", api.host),
              *defaultProfile("SERIE"),
              *defaultProfile("MOVIE"),
              *servarrs.flatMap(::connection).toTypedArray(),
              "POSTGRES_ENABLED" to true,
              "POSTGRES_HOST" to db.host,
              "POSTGRES_PORT" to db.port,
              "POSTGRES_DATABASE" to db.name,
              "POSTGRES_USERNAME" to db.username,
          )
          "POSTGRES_PASSWORD" from dbPassword
          apiKeys.forEach { (app, key) -> "${section(app)}__APIKEY" from key }
          SealedSecret(BazarrSecret.entries)
          Timezone()
        }
        Mounts {
          AppData() at "/config"
          Tmp()
          // At the very paths Radarr and Sonarr report, to write the subtitles next to the video.
          servarrs.forEach { app ->
            MediaLibrary(app.rootFolder, name = "${app.library}-library") at app.rootFolderPath
          }
        }
        // Allowed hosts rejects the kubelet's probes, which arrive with the pod IP as Host.
        StandardProbes(http("/api/system/ping", host = "localhost"))
      }
    }
    Service(api, exposing = bazarr)
  }

  private fun list(vararg items: String) =
      items.joinToString(prefix = "[", postfix = "]") { "'$it'" }

  /** The languages profile given to what Radarr or Sonarr adds later. */
  private fun defaultProfile(kind: String) =
      arrayOf(
          "DYNACONF_GENERAL__${kind}_DEFAULT_ENABLED" to true,
          "DYNACONF_GENERAL__${kind}_DEFAULT_PROFILE" to LANGUAGES_PROFILE_ID,
      )

  private fun section(app: MediaServarr) = "DYNACONF_${app.name.uppercase()}"

  private fun connection(app: MediaServarr) =
      listOf(
          "DYNACONF_GENERAL__USE_${app.name.uppercase()}" to true,
          "${section(app)}__IP" to app.api.host,
          "${section(app)}__PORT" to app.api.port,
      )
}
