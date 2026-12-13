package namespaces.databases.couchdb

import dsl.RootScope
import dsl.config.Naming
import dsl.config.toIni
import dsl.networking.Service
import dsl.pod.http
import dsl.pod.tcp
import dsl.sealedsecrets.SealedSecret
import dsl.traefik.IngressRoute
import dsl.workloads.StatefulSet
import namespaces.system.crowdsec.Bouncer
import namespaces.system.crowdsec.CrowdsecLapi
import namespaces.system.crowdsec.LeakyScenario
import namespaces.system.crowdsec.ScenarioLabels
import platform.App
import platform.AppData
import platform.Exporter
import platform.Namespace
import platform.PublicHost
import platform.ScriptJob
import platform.StatefulProbes
import platform.Variables
import platform.publishing

private val host = PublicHost("couchdb")

/** A CouchDB user and the only database it may use. */
enum class CouchDbUser(
    val role: String,
    val database: String,
    internal val sealedPassword: String,
) {
  /** Obsidian LiveSync; its password is typed by hand into the plugin. */
  OBSIDIAN("obsidian", "obsidian-vault", Secrets.userObsidian),
}

/** Its own 401s are the only sign of an attack, since it uses basic auth and not Authelia. */
val CouchDbAuthBruteForce =
    LeakyScenario(
        name = "nas-k3s/couchdb-http-auth-bf",
        description =
            "CouchDB basic-auth brute-force: repeated 401 (any verb) from the real client IP",
        filter =
            "evt.Meta.log_type == 'http_access-log' && evt.Meta.http_status == '401' && " +
                "evt.Meta.target_fqdn == '${host.name}'",
        groupby = "evt.Meta.source_ip",
        capacity = 10,
        leakspeed = "5s",
        blackhole = "5m",
        labels = ScenarioLabels(service = "couchdb", type = "bruteforce", remediation = true),
    )

/**
 * The document database of Obsidian LiveSync. Published without Authelia, which would break the
 * plugin's basic auth: CouchDB checks the credentials and CrowdSec bans the brute-force attempts.
 */
context(_: RootScope)
fun CouchDb(image: String, exporterImage: String, curlImage: String, crowdsec: CrowdsecLapi) =
    App("couchdb", Namespace.DATABASES) {
      // COUCHDB_USER and COUCHDB_PASSWORD bootstrap the admin; COUCHDB_SECRET signs the session
      // cookies, so they survive restarts.
      val admin = SealedSecret(CouchDbAdminSecret.entries)

      val couchdb = StatefulSet {
        // The image's entrypoint, started as root, chowns /opt/couchdb, read-only config included,
        // and aborts without a log line.
        RunAs(user = 5984, group = 5984)
        FsGroup(5984)
        Container(image) {
          Port("couchdb", 5984)
          Env { Secret(admin) }
          Mounts {
            AppData(at = "/opt/couchdb/data")
            // A file in local.d/, next to the docker.ini the image generates.
            File(
                "couchdb.config.ini",
                "/opt/couchdb/etc/local.d",
                toIni(couchDbConfig, Naming.SNAKE_CASE),
            )
          }
          // require_valid_user answers 401 to an anonymous /_up, so the probe is TCP.
          StatefulProbes(tcp())
        }
      }
      val service = Service.exposing(couchdb)
      IngressRoute.publishing(service, at = host, middlewares = listOf(crowdsec.Bouncer()))

      CouchDbUser.entries.forEach { user ->
        ScriptJob(
            "create-user-${user.role}",
            curlImage,
            script = "couchdb.create-user.sh",
            shell = "/bin/sh",
        ) {
          Env {
            Value("USER_NAME", user.role)
            Value("DB_NAME", user.database)
            Value("COUCHDB_HOST", "http://${service.name}:${service.port}")
            SealedSecret(mapOf("USER_PASSWORD" to user.sealedPassword))
            Secret("COUCHDB_USER", admin, CouchDbAdminSecret.COUCHDB_USER.key)
            Secret("COUCHDB_PASSWORD", admin, CouchDbAdminSecret.COUCHDB_PASSWORD.key)
          }
        }
      }

      Exporter(exporterImage, port = 9984, probe = http("/metrics")) {
        Env {
          Variables("COUCHDB_URI" to service.clusterUrl())
          // /_node/_stats needs a server admin and CouchDB has no read-only role, so the exporter
          // reuses the admin; it only GETs stats.
          Secret("COUCHDB_USERNAME", admin, CouchDbAdminSecret.COUCHDB_USER.key)
          Secret("COUCHDB_PASSWORD", admin, CouchDbAdminSecret.COUCHDB_PASSWORD.key)
        }
      }
    }
