package namespaces.databases.couchdb

import dsl.AppScope
import dsl.config.ConfigMap
import dsl.config.get
import dsl.config.toIni
import dsl.networking.Service
import dsl.pod.emptyDir
import dsl.pod.http
import dsl.pod.tcp
import dsl.sealedsecrets.SealedSecret
import dsl.traefik.Middleware
import dsl.workloads.StatefulSet
import namespaces.databases.DirectoryBackup
import namespaces.databases.USER_PASSWORD_KEY
import namespaces.system.crowdsec.Crowdsec
import namespaces.system.crowdsec.HttpStatus
import namespaces.system.crowdsec.LeakyScenario
import namespaces.system.crowdsec.Meta
import namespaces.system.crowdsec.ScenarioLabels
import namespaces.system.crowdsec.WatchedByCrowdsec
import namespaces.system.crowdsec.allOf
import platform.AppData
import platform.Cluster
import platform.Exporter
import platform.IngressRoute
import platform.Namespace
import platform.NasApp
import platform.PublicHost
import platform.StatefulProbes
import platform.Tmp
import platform.Variables
import versions.Images

/**
 * The document database of Obsidian LiveSync. Published without Authelia, which would break the
 * plugin's basic auth: CouchDB checks the credentials and CrowdSec bans the brute-force attempts.
 */
object CouchDb : NasApp("couchdb", Namespace.DATABASES), WatchedByCrowdsec {
  private val host = PublicHost("couchdb")
  val api = service(5984)

  /** Its own 401s are the only sign of an attack, since it uses basic auth and not Authelia. */
  private val authBruteForce =
      LeakyScenario(
          name = "nas-k3s/couchdb-http-auth-bf",
          description =
              "CouchDB basic-auth brute-force: repeated 401 (any verb) from the real client IP",
          filter =
              allOf(
                  Meta.logType eq "http_access-log",
                  Meta.httpStatus eq HttpStatus.UNAUTHORIZED,
                  Meta.targetFqdn eq host.name,
              ),
          groupby = Meta.sourceIp,
          capacity = 10,
          leakspeed = "5s",
          blackhole = "5m",
          labels = ScenarioLabels(service = "couchdb", type = "bruteforce", remediation = true),
      )

  override val scenarios = listOf(authBruteForce)

  override fun AppScope.declare(cluster: Cluster) {
    // COUCHDB_USER and COUCHDB_PASSWORD bootstrap the admin; COUCHDB_SECRET signs the session
    // cookies, so they survive restarts.
    val admin = SealedSecret(CouchDbAdminSecret.entries)
    val config = ConfigMap("config.ini", couchDbConfig.toIni())

    val couchdb = StatefulSet {
      Container(Images.COUCHDB) {
        Port("couchdb", 5984)
        Env { Secret(admin) }
        Mounts {
          AppData() at "/opt/couchdb/data"
          Tmp()
          // Where the image generates its docker.ini, next to our file.
          emptyDir("local-d") at "/opt/couchdb/etc/local.d"
          config at "/opt/couchdb/etc/local.d"
        }
        // require_valid_user answers 401 to an anonymous /_up, so the probe is TCP.
        StatefulProbes(tcp())
      }
    }
    Service(api, exposing = couchdb)
    IngressRoute(api, at = host, middlewares = listOf(Middleware(Crowdsec.lapi.bouncer)))

    // CouchDB only appends to its files, so they can be copied at any time:
    // https://docs.couchdb.org/en/stable/maintenance/backups.html
    DirectoryBackup()

    CouchDbUser.entries.forEach { user ->
      ProvisionJob("create-user-${user.role}", admin, api) {
        Value("USER_NAME", user.role)
        SealedSecret(mapOf(USER_PASSWORD_KEY to user.sealedPassword))
      }
    }
    CouchDbVault.entries.forEach { vault ->
      ProvisionJob("create-${vault.database}", admin, api) {
        Value("DB_NAME", vault.database)
        Value("MEMBERS", vault.members.joinToString(",", "[", "]") { "\"${it.role}\"" })
      }
    }

    Exporter(Images.COUCHDB_EXPORTER, port = 9984, probe = http("/metrics")) {
      Env {
        Variables("COUCHDB_URI" to api.url)
        // /_node/_stats needs a server admin and CouchDB has no read-only role, so the exporter
        // reuses the admin; it only GETs stats.
        "COUCHDB_USERNAME" from admin[CouchDbAdminSecret.COUCHDB_USER]
        "COUCHDB_PASSWORD" from admin[CouchDbAdminSecret.COUCHDB_PASSWORD]
      }
    }
  }
}
