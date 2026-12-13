package dsl.pod

import dsl.K8sDsl
import dsl.config.SecretRef
import dsl.config.ValuesConfigMap
import io.fabric8.kubernetes.api.model.ConfigMapKeySelectorBuilder
import io.fabric8.kubernetes.api.model.EnvVarBuilder
import io.fabric8.kubernetes.api.model.EnvVarSourceBuilder
import io.fabric8.kubernetes.api.model.ObjectFieldSelectorBuilder
import io.fabric8.kubernetes.api.model.SecretKeySelectorBuilder

@K8sDsl
class EnvScope internal constructor(internal val container: ContainerScope) {
  internal val app
    get() = container.app

  internal val workloadName
    get() = container.pod.workloadName

  private val vars
    get() = container.env

  /** Declares ConfigMap [name] with [values] and injects one variable per key. */
  fun ConfigMap(name: String, vararg values: Pair<String, Any>) {
    val keys = with(app) { ValuesConfigMap(name, values.toMap()) }
    vars += keys.map { key ->
      valueFrom(key) {
        withConfigMapKeyRef(ConfigMapKeySelectorBuilder().withName(name).withKey(key).build())
      }
    }
  }

  fun Value(name: String, value: Any) {
    vars += EnvVarBuilder().withName(name).withValue(value.toString()).build()
  }

  /** One variable per key of [secret], named after the key. */
  fun Secret(secret: SecretRef) {
    vars += secret.keys.map { key -> secretVar(key, secret, key) }
  }

  /** One variable per key of [secret] in [keys], named after the key. */
  fun Secret(secret: SecretRef, keys: Collection<String>) {
    require(secret.keys.containsAll(keys)) {
      "Secret '${secret.name}' has no keys ${keys - secret.keys}"
    }
    vars += keys.sorted().map { key -> secretVar(key, secret, key) }
  }

  fun Secret(name: String, secret: SecretRef, key: String) {
    require(key in secret.keys) { "Secret '${secret.name}' has no key '$key'" }
    vars += secretVar(name, secret, key)
  }

  /** [name] with the pod's own namespace (downward API). */
  fun PodNamespace(name: String) {
    vars +=
        valueFrom(name) {
          withFieldRef(ObjectFieldSelectorBuilder().withFieldPath("metadata.namespace").build())
        }
  }

  /** `POD_NAME` with the pod's own name (downward API). */
  fun PodName() {
    vars +=
        valueFrom("POD_NAME") {
          withFieldRef(ObjectFieldSelectorBuilder().withFieldPath("metadata.name").build())
        }
  }

  private fun secretVar(name: String, secret: SecretRef, key: String) =
      valueFrom(name) {
        withSecretKeyRef(SecretKeySelectorBuilder().withName(secret.name).withKey(key).build())
      }

  private fun valueFrom(name: String, source: EnvVarSourceBuilder.() -> EnvVarSourceBuilder) =
      EnvVarBuilder().withName(name).withValueFrom(EnvVarSourceBuilder().source().build()).build()
}
