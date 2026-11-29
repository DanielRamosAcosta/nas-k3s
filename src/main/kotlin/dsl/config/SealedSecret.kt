package dsl.config

import dsl.AppScope
import org.cdk8s.ApiObject
import org.cdk8s.ApiObjectMetadata
import org.cdk8s.ApiObjectProps
import org.cdk8s.JsonPatch

class SealedSecretRef internal constructor(val name: String, val keys: List<String>)

context(scope: AppScope)
fun SealedSecret(encryptedData: Map<String, String>, clusterWide: Boolean = false) =
    sealedSecret("${scope.name}-sealed-secret", encryptedData, clusterWide)

context(scope: AppScope)
fun SealedSecret(
    purpose: String,
    encryptedData: Map<String, String>,
    clusterWide: Boolean = false,
) = sealedSecret("${scope.name}-$purpose-sealed-secret", encryptedData, clusterWide)

context(scope: AppScope)
private fun sealedSecret(
    name: String,
    encryptedData: Map<String, String>,
    clusterWide: Boolean,
): SealedSecretRef {
  scope.sealedSecrets[name]?.let { (data, ref) ->
    check(data == encryptedData) { "SealedSecret '$name' declared twice with different data" }
    return ref
  }

  val annotations =
      if (clusterWide) mapOf("sealedsecrets.bitnami.com/cluster-wide" to "true") else null

  ApiObject(
          scope.chart,
          "sealedsecret-$name",
          ApiObjectProps.builder()
              .apiVersion("bitnami.com/v1alpha1")
              .kind("SealedSecret")
              .metadata(ApiObjectMetadata.builder().name(name).annotations(annotations).build())
              .build(),
      )
      .addJsonPatch(JsonPatch.add("/spec", mapOf("encryptedData" to encryptedData)))

  return SealedSecretRef(name, encryptedData.keys.sorted()).also {
    scope.sealedSecrets[name] = encryptedData to it
  }
}
