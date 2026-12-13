package dsl.pod

import dsl.K8sDsl
import dsl.config.SecretRef
import dsl.config.ValuesConfigMap
import org.cdk8s.plus33.k8s.ConfigMapKeySelector
import org.cdk8s.plus33.k8s.EnvVar
import org.cdk8s.plus33.k8s.EnvVarSource
import org.cdk8s.plus33.k8s.ObjectFieldSelector
import org.cdk8s.plus33.k8s.SecretKeySelector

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
        configMapKeyRef(ConfigMapKeySelector.builder().name(name).key(key).build())
      }
    }
  }

  fun Value(name: String, value: Any) {
    vars += EnvVar.builder().name(name).value(value.toString()).build()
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
          fieldRef(ObjectFieldSelector.builder().fieldPath("metadata.namespace").build())
        }
  }

  /** `POD_NAME` with the pod's own name (downward API). */
  fun PodName() {
    vars +=
        valueFrom("POD_NAME") {
          fieldRef(ObjectFieldSelector.builder().fieldPath("metadata.name").build())
        }
  }

  private fun secretVar(name: String, secret: SecretRef, key: String) =
      valueFrom(name) {
        secretKeyRef(SecretKeySelector.builder().name(secret.name).key(key).build())
      }

  private fun valueFrom(name: String, source: EnvVarSource.Builder.() -> EnvVarSource.Builder) =
      EnvVar.builder().name(name).valueFrom(EnvVarSource.builder().source().build()).build()
}
