package dsl.sealedsecrets

import dsl.AppScope
import dsl.config.SecretRef
import dsl.customResource
import dsl.objectMeta
import dsl.pod.EnvScope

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
    declareSealedSecret(sealedSecretName(scope.name, purpose), encryptedData, clusterWide)

internal fun sealedSecretName(app: String, purpose: String?) =
    listOfNotNull(app, purpose, "sealed-secret").joinToString("-")

/** Like the map variant, for the keys of a sealed-secret enum (`XSecret.entries`). */
context(_: AppScope)
fun SealedSecret(
    keys: Collection<SealedKey>,
    purpose: String? = null,
    clusterWide: Boolean = false,
): SecretRef = SealedSecret(keys.encryptedData(), purpose, clusterWide)

private fun Collection<SealedKey>.encryptedData() = associate { it.key to it.ciphertext }

/**
 * A single sealed value one app shares with another, e.g. a database password: whoever emits it
 * gets its own copy, `<app>-<purpose>-sealed-secret`, since a Secret is only readable from its own
 * namespace.
 */
class SharedSealedEntry
internal constructor(
    val key: String,
    internal val ciphertext: String,
    val purpose: String,
    val clusterWide: Boolean,
)

/**
 * Emits [entry] as SealedSecret `<app>-<purpose>-sealed-secret`. The app the entry belongs to can
 * shorten the [purpose], which otherwise repeats its name.
 */
context(_: AppScope)
fun SealedSecret(entry: SharedSealedEntry, purpose: String = entry.purpose): SecretRef =
    SealedSecret(mapOf(entry.key to entry.ciphertext), purpose, entry.clusterWide)

/**
 * A SealedSecret of app [app] known before it renders, for another app that mounts it by name.
 * [SealedSecret] emits it.
 */
class SealedSecretRef
internal constructor(
    internal val app: String,
    purpose: String?,
    keys: Collection<SealedKey>,
    internal val clusterWide: Boolean,
) {
  internal val encryptedData = keys.encryptedData()
  /** The Secret it unseals into. */
  val secret = SecretRef(sealedSecretName(app, purpose), encryptedData.keys.sorted())
}

context(scope: AppScope)
fun SealedSecret(ref: SealedSecretRef): SecretRef {
  check(ref.app == scope.name) { "SealedSecret '${ref.secret.name}' belongs to app '${ref.app}'" }
  return declareSealedSecret(ref.secret.name, ref.encryptedData, ref.clusterWide)
}

/**
 * SealedSecret [name], for a consumer that only reads a Secret of that exact name; [labels] go on
 * the unsealed Secret too, for consumers that look their Secrets up by label.
 */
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
                ),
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

/** Declares SealedSecret `<workload>-sealed-secret` and injects all its keys as variables. */
fun EnvScope.SealedSecret(encryptedData: Map<String, String>, clusterWide: Boolean = false) {
  val name = "$workloadName-sealed-secret"
  val secret = with(app) { declareSealedSecret(name, encryptedData, clusterWide) }
  Secret(secret)
}

/** Like the map variant, for the keys of a sealed-secret enum (`XSecret.entries`). */
fun EnvScope.SealedSecret(keys: Collection<SealedKey>, clusterWide: Boolean = false) =
    SealedSecret(keys.encryptedData(), clusterWide)
