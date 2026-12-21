package namespaces.databases.couchdb

import dsl.AppScope
import dsl.config.SecretRef
import dsl.config.get
import dsl.networking.ServiceRef
import dsl.pod.EnvScope
import platform.ScriptJob
import versions.Images

/** Job `<app>-<purpose>` running `provision.sh` against [server] as the [admin], plus its [env]. */
context(_: AppScope)
internal fun ProvisionJob(
    purpose: String,
    admin: SecretRef,
    server: ServiceRef,
    env: EnvScope.() -> Unit,
) =
    ScriptJob(purpose, Images.CURL, script = "provision.sh", shell = "/bin/sh") {
      Env {
        Value("COUCHDB_HOST", server.localUrl)
        "COUCHDB_USER" from admin[CouchDbAdminSecret.COUCHDB_USER]
        "COUCHDB_PASSWORD" from admin[CouchDbAdminSecret.COUCHDB_PASSWORD]
        env()
      }
    }
