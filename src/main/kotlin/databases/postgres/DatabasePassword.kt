package databases.postgres

import dsl.AppScope
import dsl.SealedSecret
import dsl.SealedSecretRef

context(_: AppScope)
fun DatabasePassword(user: PostgresUser, env: String): SealedSecretRef =
    SealedSecret("shared", mapOf(env to user.sealedPassword), clusterWide = true)
