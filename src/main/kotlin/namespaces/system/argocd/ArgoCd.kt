package namespaces.system.argocd

import dsl.AppScope
import dsl.config.SecretRef
import dsl.config.toValues
import dsl.config.toYaml
import dsl.helm.HelmChart
import dsl.sealedsecrets.NamedSealedSecret
import dsl.sealedsecrets.SealedKey
import namespaces.auth.authelia.ADMINS_GROUP
import namespaces.auth.authelia.Authelia
import namespaces.auth.authelia.ClaimsPolicy
import namespaces.auth.authelia.OidcClient
import namespaces.auth.authelia.OidcClientCredential
import namespaces.auth.authelia.UsesSso
import namespaces.auth.authelia.sealed
import namespaces.databases.valkey.Valkey
import namespaces.databases.valkey.ValkeyDatabase
import platform.AppOfApps
import platform.Cluster
import platform.IngressRoute
import platform.Namespace
import platform.NasApp
import platform.PublicHost
import versions.Charts

/** Syncs every app of the NAS from the `manifests` branch. */
object ArgoCd : NasApp("argocd", Namespace.ARGOCD), UsesSso, AppOfApps {
  private val host = PublicHost("argocd")
  private val scopes = listOf("openid", "email", "groups", "offline_access")
  private val policy = ClaimsPolicy("argocd", idToken = listOf("email", "groups"))
  private val server = service(80, purpose = "server")

  private val client =
      OidcClient(
          clientId = "argocd",
          clientName = "ArgoCD",
          clientSecret = sealed(OidcClientCredential.ARGOCD_CLIENT_SECRET_DIGEST),
          claimsPolicy = policy,
          consentMode = "implicit",
          redirectUris = host.urls("/auth/callback"),
          scopes = scopes,
          grantTypes = listOf("authorization_code", "refresh_token"),
      )

  // The `argocd` CLI, which logs in through a local callback.
  private val cliClient =
      OidcClient(
          clientId = "argocd-cli",
          clientName = "ArgoCD CLI",
          public = true,
          claimsPolicy = policy,
          consentMode = "implicit",
          pkceChallengeMethod = "S256",
          redirectUris = listOf("http://localhost:8085/auth/callback"),
          scopes = listOf("openid", "offline_access", "email", "groups"),
          grantTypes = listOf("authorization_code", "refresh_token"),
      )

  override val oidcClients = listOf(client, cliClient)

  override fun AppScope.declare(cluster: Cluster) {
    // Argo CD only reads Secrets labelled part of it.
    val partOfArgoCd = mapOf("app.kubernetes.io/part-of" to "argocd")
    NamedSealedSecret("argocd-secret", ArgoCdServerSecret.entries, partOfArgoCd)
    val oidc = NamedSealedSecret("argocd-oidc-secret", ArgoCdOidcSecret.entries, partOfArgoCd)
    val redis = Valkey[ValkeyDatabase.ARGOCD]

    val values =
        ArgoCdValues(
            global = Global(domain = host.name),
            dex = Toggle(false),
            redis = Toggle(false),
            notifications = Toggle(false),
            externalRedis = ExternalRedis(host = redis.host),
            configs =
                Configs(
                    commandParameters =
                        CommandParameters(serverInsecure = true, redisDb = redis.index),
                    settings =
                        Settings(
                            adminEnabled = "false",
                            oidcConfig =
                                OidcConfig(
                                        name = "Authelia",
                                        issuer = Authelia.provider.issuerUrl,
                                        clientID = client.clientId,
                                        clientSecret =
                                            oidc.reference(ArgoCdOidcSecret.CLIENT_SECRET),
                                        cliClientID = cliClient.clientId,
                                        requestedScopes = scopes,
                                    )
                                    .toYaml(),
                        ),
                    rbac = Rbac(policyCsv = "g, $ADMINS_GROUP, role:admin"),
                    secret = SecretConfig(createSecret = false),
                ),
        )

    HelmChart(Charts.ARGO_CD, values = values.toValues()) { Renders(server) }
    IngressRoute(server, at = host)
  }
}

private fun SecretRef.reference(key: SealedKey) = "$$name:${key.key}"
