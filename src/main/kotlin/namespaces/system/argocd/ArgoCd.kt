package namespaces.system.argocd

import dsl.AppScope
import dsl.config.toValues
import dsl.helm.HelmChart
import dsl.sealedsecrets.NamedSealedSecret
import dsl.sealedsecrets.SealedSecret
import namespaces.databases.valkey.Valkey
import namespaces.databases.valkey.ValkeyDatabase
import platform.AppOfApps
import platform.Cluster
import platform.Namespace
import platform.NasApp
import versions.Charts

/**
 * Syncs every app of the NAS from the `manifests` branch. Its API server, which could change
 * anything in the cluster, is not deployed: `scripts/argocd-ui.sh` runs the UI on demand, with the
 * access of whoever starts it.
 */
object ArgoCd : NasApp("argocd", Namespace.ARGOCD), AppOfApps {
  override fun AppScope.declare(cluster: Cluster) {
    // Argo CD only reads Secrets labelled part of it.
    val partOfArgoCd = mapOf("app.kubernetes.io/part-of" to "argocd")
    NamedSealedSecret("argocd-secret", ArgoCdServerSecret.entries, partOfArgoCd)
    val redis = Valkey[ValkeyDatabase.ARGOCD]
    val username = ArgoCdValkeySecret.USERNAME
    val redisLogin =
        SealedSecret(
            mapOf(
                username.key to username.ciphertext,
                "redis-password" to redis.password().ciphertext,
            ),
            purpose = "valkey",
            clusterWide = true,
        )

    val values =
        ArgoCdValues(
            server = Toggle(false),
            dex = Toggle(false),
            redis = Toggle(false),
            notifications = Toggle(false),
            externalRedis = ExternalRedis(host = redis.host, existingSecret = redisLogin.name),
            configs =
                Configs(
                    commandParameters = CommandParameters(redisDb = redis.index),
                    settings = Settings(adminEnabled = "false"),
                    secret = SecretConfig(createSecret = false),
                ),
        )

    HelmChart(Charts.ARGO_CD, values = values.toValues()) {}
  }
}
