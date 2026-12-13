package namespaces.system.argocd

import dsl.RootScope
import dsl.config.SecretRef
import dsl.config.toValues
import dsl.config.toYaml
import dsl.helm.HelmChart
import dsl.sealedsecrets.NamedSealedSecret
import dsl.sealedsecrets.SealedKey
import dsl.traefik.IngressRoute
import namespaces.auth.authelia.ADMINS_GROUP
import namespaces.auth.authelia.ClaimsPolicy
import namespaces.auth.authelia.OidcClient
import namespaces.auth.authelia.OidcClientCredential
import namespaces.auth.authelia.OidcProvider
import namespaces.auth.authelia.sealed
import namespaces.databases.valkey.ValkeyDatabase
import namespaces.databases.valkey.ValkeyServer
import platform.App
import platform.Namespace
import platform.PublicHost
import platform.publishing

private val host = PublicHost("argocd")
private val scopes = listOf("openid", "email", "groups", "offline_access")
private val policy = ClaimsPolicy("argocd", idToken = listOf("email", "groups"))

val ArgoCdOidcClient =
    OidcClient(
        clientId = sealed(OidcClientCredential.ARGOCD_CLIENT_ID),
        clientName = "ArgoCD",
        clientSecret = sealed(OidcClientCredential.ARGOCD_CLIENT_SECRET_DIGEST),
        claimsPolicy = policy,
        consentMode = "implicit",
        redirectUris = host.urls("/auth/callback"),
        scopes = scopes,
        grantTypes = listOf("authorization_code", "refresh_token"),
    )

/** The `argocd` CLI, which logs in through a local callback. */
val ArgoCdCliOidcClient =
    OidcClient(
        clientId = sealed(OidcClientCredential.ARGOCD_CLI_CLIENT_ID),
        clientName = "ArgoCD CLI",
        public = true,
        claimsPolicy = policy,
        consentMode = "implicit",
        pkceChallengeMethod = "S256",
        redirectUris = listOf("http://localhost:8085/auth/callback"),
        scopes = listOf("openid", "offline_access", "email", "groups"),
        grantTypes = listOf("authorization_code", "refresh_token"),
    )

/** Syncs every app of the NAS from the `manifests` branch. */
context(_: RootScope)
fun ArgoCd(chartVersion: String, sso: OidcProvider, cache: ValkeyServer) =
    App("argocd", Namespace.ARGOCD) {
      // Argo CD only reads Secrets labelled part of it.
      val partOfArgoCd = mapOf("app.kubernetes.io/part-of" to "argocd")
      NamedSealedSecret("argocd-secret", ArgoCdServerSecret.entries, partOfArgoCd)
      val oidc = NamedSealedSecret("argocd-oidc-secret", ArgoCdOidcSecret.entries, partOfArgoCd)
      val redis = cache.database(ValkeyDatabase.ARGOCD)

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
                                  toYaml(
                                      OidcConfig(
                                          name = "Authelia",
                                          issuer = sso.issuerUrl,
                                          clientID = oidc.reference(ArgoCdOidcSecret.CLIENT_ID),
                                          clientSecret =
                                              oidc.reference(ArgoCdOidcSecret.CLIENT_SECRET),
                                          cliClientID =
                                              oidc.reference(ArgoCdOidcSecret.CLI_CLIENT_ID),
                                          requestedScopes = scopes,
                                      )
                                  ),
                          ),
                      rbac = Rbac(policyCsv = "g, $ADMINS_GROUP, role:admin"),
                      secret = SecretConfig(createSecret = false),
                  ),
          )

      val server =
          HelmChart(
              repo = "https://argoproj.github.io/argo-helm",
              chart = "argo-cd",
              version = chartVersion,
              values = toValues(values),
          ) {
            Service("argocd-server", port = 80)
          }
      IngressRoute.publishing(server, at = host)
    }

private fun SecretRef.reference(key: SealedKey) = "$$name:${key.key}"
