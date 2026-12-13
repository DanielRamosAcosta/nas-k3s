package namespaces.databases.postgres

import dsl.AppScope
import dsl.config.SecretRef
import namespaces.databases.CreateMonitoringUserJob
import namespaces.databases.CreateUserJobs

context(_: AppScope)
internal fun Users(image: String, admin: SecretRef) {
  CreateUserJobs(PostgresUser.entries, image, admin)
  CreateMonitoringUserJob(image, admin, PostgresMonitoringSecret.entries)
}
