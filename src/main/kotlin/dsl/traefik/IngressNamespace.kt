package dsl.traefik

import dsl.AppScope
import dsl.RootScope
import dsl.manifestTree
import dsl.networking.ServiceRef
import dsl.objectMeta
import dsl.pod.NamespaceAccessScope
import dsl.sealedsecrets.SealedKey
import dsl.sealedsecrets.SealedSecret
import io.fabric8.kubernetes.api.model.NamespaceBuilder
import io.fabric8.kubernetes.api.model.ServiceBuilder
import io.fabric8.kubernetes.api.model.rbac.RoleBindingBuilder
import io.fabric8.kubernetes.api.model.rbac.RoleBuilder

/**
 * The only namespace that Traefik watches. It reads every Secret of the ones it does, and limiting
 * it by name leaves it without routes.
 */
const val INGRESS_NAMESPACE = "ingress"

private const val TRAEFIK_API = "traefik.io/v1alpha1"

/** A Secret that Traefik reads through the API. */
class IngressSecretRef internal constructor(val name: String)

context(_: AppScope)
fun IngressSecret(keys: Collection<SealedKey>, purpose: String): IngressSecretRef =
    IngressSecretRef(SealedSecret(keys, purpose, namespace = INGRESS_NAMESPACE).name)

context(scope: AppScope)
fun IngressNamespace(traefikServiceAccount: String) {
  val name = scope.name
  val access =
      NamespaceAccessScope().apply {
        Allow("", listOf("configmaps", "secrets", "services"), "get", "list", "watch")
        ListWatch("discovery.k8s.io", "endpointslices")
        Allow(
            "traefik.io",
            listOf(
                "ingressroutes",
                "ingressroutetcps",
                "ingressrouteudps",
                "middlewares",
                "middlewaretcps",
                "serverstransports",
                "serverstransporttcps",
                "tlsoptions",
                "tlsstores",
                "traefikservices",
            ),
            "get",
            "list",
            "watch",
        )
      }
  scope.add(
      NamespaceBuilder()
          .withMetadata(
              objectMeta(
                  INGRESS_NAMESPACE,
                  annotations = mapOf("argocd.argoproj.io/sync-options" to "Prune=false"),
              )
          )
          .build()
  )
  scope.add(RoleBuilder().withMetadata(ingressMeta(name)).withRules(access.rules).build())
  scope.add(
      RoleBindingBuilder()
          .withMetadata(ingressMeta(name))
          .withNewRoleRef("rbac.authorization.k8s.io", "Role", name)
          .addNewSubject(null, "ServiceAccount", traefikServiceAccount, scope.namespace)
          .build()
  )
}

context(scope: AppScope)
internal fun TraefikResource(
    kind: String,
    name: String,
    spec: Map<String, Any>,
    annotations: Map<String, String> = emptyMap(),
) {
  scope.add(dsl.customResource(TRAEFIK_API, kind, ingressMeta(name, annotations), spec))
}

/** Traefik only follows the Services of the namespace it watches. */
context(scope: AppScope)
internal fun backendOf(service: ServiceRef): String =
    scope.once("backend:${service.host}") {
      val name = "to-${service.name}"
      scope.add(
          ServiceBuilder()
              .withMetadata(ingressMeta(name))
              .withNewSpec()
              .withType("ExternalName")
              .withExternalName(service.host)
              .endSpec()
              .build()
      )
      name
    }

private fun ingressMeta(name: String, annotations: Map<String, String> = emptyMap()) =
    objectMeta(name, annotations = annotations).apply { namespace = INGRESS_NAMESPACE }

/** Whatever lives next to the routes is within reach of Traefik. */
fun RootScope.RequireOnlyIngressSecrets() {
  val residents = apps.filter { it.namespace == INGRESS_NAMESPACE }.map { it.name }
  check(residents.isEmpty()) { "Apps in the namespace of Traefik: $residents" }

  val objects = apps.flatMap { it.objects }.filter { it.metadata.namespace == INGRESS_NAMESPACE }
  val referenced = buildSet {
    objects
        .filter { it.apiVersion == TRAEFIK_API }
        .forEach { resource ->
          val spec = manifestTree(resource).path("spec")
          spec.path("clientAuth").path("secretNames").forEach { add(it.asString()) }
          add(spec.path("basicAuth").path("secret").asString(""))
        }
  }
  val unused =
      objects
          .filter { it.kind == "SealedSecret" || it.kind == "Secret" }
          .map { it.metadata.name }
          .filterNot { it in referenced }
  check(unused.isEmpty()) { "Secrets within reach of Traefik that it does not use: $unused" }
}
