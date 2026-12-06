package namespaces.databases.postgres

import dsl.AppScope
import dsl.config.SealedSecretRef
import namespaces.databases.CreateMonitoringUserJob
import namespaces.databases.CreateUserJobs

context(_: AppScope)
internal fun Users(image: String, admin: SealedSecretRef) {
  CreateUserJobs(PostgresUser.entries, image, admin)
  CreateMonitoringUserJob(image, admin, Secrets.monitoring)
}
