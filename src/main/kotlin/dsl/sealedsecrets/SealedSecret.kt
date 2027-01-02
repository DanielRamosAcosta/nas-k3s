package dsl.sealedsecrets

import dsl.AppScope
import dsl.config.SecretRef
import dsl.customResource
import dsl.objectMeta
import dsl.pod.EnvScope

context(scope: AppScope)
fun SealedSecret(
    encryptedData: Map<String, String>,
    purpose: String? = null,
    clusterWide: Boolean = false,
): SecretRef =
    declareSealedSecret(sealedSecretName(scope.name, purpose), encryptedData, clusterWide)

internal fun sealedSecretName(app: String, purpose: String?) =
    listOfNotNull(app, purpose, "sealed-secret").joinToString("-")

context(scope: AppScope)
fun SealedSecret(
    keys: Collection<SealedKey>,
    purpose: String? = null,
    clusterWide: Boolean = false,
    namespace: String? = null,
): SecretRef =
    declareSealedSecret(
        sealedSecretName(scope.name, purpose),
        keys.encryptedData(),
        clusterWide,
        namespace = namespace,
    )

private fun Collection<SealedKey>.encryptedData() = associate { it.key to it.ciphertext }

class SharedSealedEntry
internal constructor(
    val key: String,
    internal val ciphertext: String,
    val purpose: String,
    val clusterWide: Boolean,
)

context(_: AppScope)
fun SealedSecret(entry: SharedSealedEntry, purpose: String = entry.purpose): SecretRef =
    SealedSecret(mapOf(entry.key to entry.ciphertext), purpose, entry.clusterWide)

class SealedSecretRef
internal constructor(
    internal val app: String,
    purpose: String?,
    keys: Collection<SealedKey>,
    internal val clusterWide: Boolean,
) {
  internal val encryptedData = keys.encryptedData()
  val secret = SecretRef(sealedSecretName(app, purpose), encryptedData.keys.sorted())
}

context(scope: AppScope)
fun SealedSecret(ref: SealedSecretRef): SecretRef {
  check(ref.app == scope.name) { "SealedSecret '${ref.secret.name}' belongs to app '${ref.app}'" }
  return declareSealedSecret(ref.secret.name, ref.encryptedData, ref.clusterWide)
}

context(_: AppScope)
fun NamedSealedSecret(
    name: String,
    keys: Collection<SealedKey>,
    labels: Map<String, String> = emptyMap(),
): SecretRef = declareSealedSecret(name, keys.encryptedData(), clusterWide = false, labels)

context(scope: AppScope)
private fun declareSealedSecret(
    name: String,
    encryptedData: Map<String, String>,
    clusterWide: Boolean,
    labels: Map<String, String> = emptyMap(),
    namespace: String? = null,
): SecretRef {
  val (data, ref) =
      scope.once("sealedsecret:$name") {
        scope.add(
            customResource(
                "bitnami.com/v1alpha1",
                "SealedSecret",
                objectMeta(
                        name,
                        labels,
                        if (clusterWide) mapOf("sealedsecrets.bitnami.com/cluster-wide" to "true")
                        else emptyMap(),
                    )
                    .apply { this.namespace = namespace },
                listOfNotNull(
                        "encryptedData" to encryptedData,
                        labels
                            .takeIf { it.isNotEmpty() }
                            ?.let { "template" to mapOf("metadata" to mapOf("labels" to it)) },
                    )
                    .toMap(),
            )
        )
        encryptedData to SecretRef(name, encryptedData.keys.sorted())
      }
  check(data == encryptedData) { "SealedSecret '$name' declared twice with different data" }
  return ref
}

fun EnvScope.SealedSecret(encryptedData: Map<String, String>, clusterWide: Boolean = false) {
  val name = "$workloadName-sealed-secret"
  val secret = with(app) { declareSealedSecret(name, encryptedData, clusterWide) }
  Secret(secret)
}

fun EnvScope.SealedSecret(keys: Collection<SealedKey>, clusterWide: Boolean = false) =
    SealedSecret(keys.encryptedData(), clusterWide)
