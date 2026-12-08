package dsl.sealedsecrets

import dsl.AppScope
import dsl.config.SecretRef
import dsl.pod.EnvScope
import org.cdk8s.ApiObject
import org.cdk8s.ApiObjectMetadata
import org.cdk8s.ApiObjectProps
import org.cdk8s.JsonPatch

/**
 * Bitnami SealedSecret `<app>[-<purpose>]-sealed-secret`, unsealed in-cluster into a Secret of the
 * same name. [clusterWide] ciphertexts unseal under any name and namespace, so the same value can
 * be shared between apps.
 */
context(scope: AppScope)
fun SealedSecret(
    encryptedData: Map<String, String>,
    purpose: String? = null,
    clusterWide: Boolean = false,
): SecretRef =
    declareSealedSecret(
        listOfNotNull(scope.name, purpose, "sealed-secret").joinToString("-"),
        encryptedData,
        clusterWide,
    )

context(scope: AppScope)
private fun declareSealedSecret(
    name: String,
    encryptedData: Map<String, String>,
    clusterWide: Boolean,
): SecretRef {
  val (data, ref) =
      scope.once("sealedsecret:$name") {
        ApiObject(
                scope.chart,
                "sealedsecret-$name",
                ApiObjectProps.builder()
                    .apiVersion("bitnami.com/v1alpha1")
                    .kind("SealedSecret")
                    .metadata(
                        ApiObjectMetadata.builder()
                            .name(name)
                            .annotations(
                                if (clusterWide)
                                    mapOf("sealedsecrets.bitnami.com/cluster-wide" to "true")
                                else null
                            )
                            .build()
                    )
                    .build(),
            )
            .addJsonPatch(JsonPatch.add("/spec", mapOf("encryptedData" to encryptedData)))
        encryptedData to SecretRef(name, encryptedData.keys.sorted())
      }
  check(data == encryptedData) { "SealedSecret '$name' declared twice with different data" }
  return ref
}

/** Declares SealedSecret `<workload>-sealed-secret` and injects all its keys as variables. */
fun EnvScope.SealedSecret(encryptedData: Map<String, String>, clusterWide: Boolean = false) {
  val name = "$workloadName-sealed-secret"
  val secret = with(app) { declareSealedSecret(name, encryptedData, clusterWide) }
  Secret(secret)
}
