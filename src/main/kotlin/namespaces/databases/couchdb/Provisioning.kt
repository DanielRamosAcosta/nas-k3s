package namespaces.databases.couchdb

import dsl.AppScope
import dsl.config.SecretRef
import dsl.config.get
import dsl.networking.Reaches
import dsl.networking.ServiceRef
import dsl.pod.EnvScope
import platform.ScriptJob
import versions.Images

context(_: AppScope)
internal fun ProvisionJob(
    purpose: String,
    admin: SecretRef,
    server: ServiceRef,
    env: EnvScope.() -> Unit,
) =
    ScriptJob(
        purpose,
        Images.CURL,
        script = "provision.sh",
        shell = "/bin/sh",
        pod = { Reaches(server) },
    ) {
      Env {
        Value("COUCHDB_HOST", server.localUrl)
        "COUCHDB_USER" from admin[CouchDbAdminSecret.COUCHDB_USER]
        "COUCHDB_PASSWORD" from admin[CouchDbAdminSecret.COUCHDB_PASSWORD]
        env()
      }
    }
