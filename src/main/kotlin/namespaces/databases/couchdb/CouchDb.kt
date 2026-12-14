package namespaces.databases.couchdb

import dsl.AppScope
import dsl.config.ConfigMap
import dsl.config.get
import dsl.config.toIni
import dsl.networking.Service
import dsl.pod.http
import dsl.pod.tcp
import dsl.sealedsecrets.SealedSecret
import dsl.traefik.Middleware
import dsl.workloads.StatefulSet
import namespaces.databases.USER_PASSWORD_KEY
import namespaces.system.crowdsec.Crowdsec
import namespaces.system.crowdsec.LeakyScenario
import namespaces.system.crowdsec.ScenarioLabels
import namespaces.system.crowdsec.WatchedByCrowdsec
import platform.AppData
import platform.Cluster
import platform.Exporter
import platform.IngressRoute
import platform.Namespace
import platform.NasApp
import platform.PublicHost
import platform.ScriptJob
import platform.StatefulProbes
import platform.Variables
import versions.Images

/** A CouchDB user and the only database it may use. */
enum class CouchDbUser(
    val role: String,
    val database: String,
    internal val sealedPassword: String,
) {
  /** Obsidian LiveSync; its password is typed by hand into the plugin. */
  OBSIDIAN(
      "obsidian",
      "obsidian-vault",
      "AgBVqY+4S+OOZJ+LTI0TuivzpyNS2il8vuls5v7GTtnfpvqyeI6b9lbi3bBe+N7TYMn2pThFXFyyHX5Vfm7dIb4Og0qhwG0SPq+tPNypNnMsDElSCNLE7vZsHzdbB4BbE/Ic4PXpageLJdnDy8SGHjzgtETldeCV5v5b4QwkedTh9lz3SEVqP7yLCRhLHCFnsWg7jwkOJc5bBcIWthj4JlJGRcFcNBmNciRTpgZAc8KfjXBuCFKuFrb+UWd+LNSe6irEX5eySPHZ23pOz8fBTyJgpe+yzLruSJ1zjWZ4NeBEjrOsorqXbznX+OLlbiSSL/M8Xu/VeZyDqYt+Pm56iLFf9Fu5GwMyxgTkEwLBocKO1WKrw9L4UKfKBjKOr6+zcv7PLWFQvhwm0wcZ5421hFcvpdmw9xH6/TnkkDky8Xqck5xSMXepDEGo2u+9r5MaXa6oqJ1WmiufgSwEJBxQJkGwiBRiSEt+BhwE6GwQRjUKmDCuvtbRRvpT2BECISnTn6Es4Pb2yQNeQOBlTKylNh2PIXhA+F3nAo7XpZ/FrmympTM6/ylqj1S5Pcpf9QrYw+CPdUg5LtNVqoScmce7PZfB+rQP4qT4Ke93pH9+DwRho3BWTb9CFQYCe/3IwfbQAk0EIVjYhaMgOwcDIHxQ8ogxJL7zmguczMJoVFMizj2/UQgnNONwUzhnpR+yXYx85JQkOkrxEbY51TxyYa2RGczHKWcQ5M2F4OTbkEg+c1MokQ==",
  ),
}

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
              "evt.Meta.log_type == 'http_access-log' && evt.Meta.http_status == '401' && " +
                  "evt.Meta.target_fqdn == '${host.name}'",
          groupby = "evt.Meta.source_ip",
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
      // The image's entrypoint, started as root, chowns /opt/couchdb, read-only config included,
      // and aborts without a log line.
      RunAs(user = 5984, group = 5984)
      FsGroup(5984)
      Container(Images.COUCHDB) {
        Port("couchdb", 5984)
        Env { Secret(admin) }
        Mounts {
          AppData() at "/opt/couchdb/data"
          // A file in local.d/, next to the docker.ini the image generates.
          config at "/opt/couchdb/etc/local.d"
        }
        // require_valid_user answers 401 to an anonymous /_up, so the probe is TCP.
        StatefulProbes(tcp())
      }
    }
    Service(api, exposing = couchdb)
    IngressRoute(api, at = host, middlewares = listOf(Middleware(Crowdsec.lapi.bouncer)))

    CouchDbUser.entries.forEach { user ->
      ScriptJob(
          "create-user-${user.role}",
          Images.CURL,
          script = "create-user.sh",
          shell = "/bin/sh",
      ) {
        Env {
          Value("USER_NAME", user.role)
          Value("DB_NAME", user.database)
          Value("COUCHDB_HOST", api.localUrl)
          SealedSecret(mapOf(USER_PASSWORD_KEY to user.sealedPassword))
          "COUCHDB_USER" from admin[CouchDbAdminSecret.COUCHDB_USER]
          "COUCHDB_PASSWORD" from admin[CouchDbAdminSecret.COUCHDB_PASSWORD]
        }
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
