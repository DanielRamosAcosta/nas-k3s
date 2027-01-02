package namespaces.system.argocd

import dsl.AppScope
import dsl.config.toValues
import dsl.helm.HelmChart
import dsl.networking.Reaches
import dsl.pod.Gi
import dsl.pod.Mi
import dsl.sealedsecrets.NamedSealedSecret
import dsl.sealedsecrets.SealedSecret
import namespaces.databases.valkey.Valkey
import namespaces.databases.valkey.ValkeyDatabase
import platform.AppOfApps
import platform.Cluster
import platform.Internet
import platform.Namespace
import platform.NasApp
import versions.Charts

object ArgoCd : NasApp("argocd", Namespace.ARGOCD), AppOfApps {
  private val repoServer = service(8081, purpose = "repo-server")

  override fun AppScope.declare(cluster: Cluster) {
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
            global = Global(networkPolicy = NetworkPolicyValues(create = false)),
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

    HelmChart(Charts.ARGO_CD, values = values.toValues()) {
      Renders(repoServer)
      Memory("argocd-application-controller", typical = 256.Mi, max = 1.Gi)
      Memory("argocd-applicationset-controller", typical = 32.Mi, max = 256.Mi)
      Memory("argocd-repo-server", typical = 64.Mi, max = 512.Mi)
      PodsOf("argocd-application-controller") { Reaches(redis, repoServer) }
      PodsOf("argocd-repo-server") { Reaches(redis, Internet.https) }
    }
  }
}
