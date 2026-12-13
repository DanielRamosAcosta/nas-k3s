package namespaces.databases.postgres

import dsl.AppScope
import dsl.config.SecretRef
import dsl.networking.ServiceRef
import namespaces.databases.CreateMonitoringUserJob
import namespaces.databases.CreateUserJobs

context(_: AppScope)
internal fun Users(image: String, admin: SecretRef, server: ServiceRef) {
  CreateUserJobs(PostgresUser.entries, image, admin, "POSTGRES_HOST", server)
  CreateMonitoringUserJob(image, admin, PostgresMonitoringSecret.entries, "POSTGRES_HOST", server)
}
