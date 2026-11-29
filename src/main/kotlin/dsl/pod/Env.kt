package dsl.pod

import dsl.K8sDsl
import dsl.TIMEZONE
import dsl.config.SealedSecret
import dsl.config.SealedSecretRef
import dsl.config.envConfigMap
import imports.k8s.ConfigMapKeySelector
import imports.k8s.EnvVar
import imports.k8s.EnvVarSource
import imports.k8s.ObjectFieldSelector
import imports.k8s.SecretKeySelector

@K8sDsl
class EnvScope internal constructor(private val container: ContainerScope) {
  internal val app
    get() = container.app

  private val vars
    get() = container.env

  /** `<workload>-config-env` with these values, one variable per key. */
  fun ConfigMap(vararg values: Pair<String, Any>) {
    val name = "${container.workload}-config-env"
    val configMap = with(app) { envConfigMap(name, values.toMap()) }
    vars +=
        configMap.keys.map { key ->
          valueFrom(key) {
            configMapKeyRef(ConfigMapKeySelector.builder().name(configMap.name).key(key).build())
          }
        }
  }

  /** Declares `<app>[-<purpose>]-sealed-secret` and injects all its keys. */
  fun SealedSecret(
      encryptedData: Map<String, String>,
      purpose: String? = null,
      clusterWide: Boolean = false,
  ) {
    val secret =
        with(app) {
          if (purpose == null) SealedSecret(encryptedData, clusterWide)
          else SealedSecret(purpose, encryptedData, clusterWide)
        }
    Secret(secret)
  }

  fun Value(name: String, value: Any) {
    vars += EnvVar.builder().name(name).value(value.toString()).build()
  }

  fun Secret(secret: SealedSecretRef) {
    vars += secret.keys.map { key -> secretVar(key, secret, key) }
  }

  fun Secret(name: String, secret: SealedSecretRef, key: String) {
    require(key in secret.keys) { "Secret '${secret.name}' has no key '$key'" }
    vars += secretVar(name, secret, key)
  }

  fun Timezone() = Value("TZ", TIMEZONE)

  fun PodName() {
    vars +=
        valueFrom("POD_NAME") {
          fieldRef(ObjectFieldSelector.builder().fieldPath("metadata.name").build())
        }
  }

  private fun secretVar(name: String, secret: SealedSecretRef, key: String) =
      valueFrom(name) {
        secretKeyRef(SecretKeySelector.builder().name(secret.name).key(key).build())
      }

  private fun valueFrom(name: String, source: EnvVarSource.Builder.() -> EnvVarSource.Builder) =
      EnvVar.builder().name(name).valueFrom(EnvVarSource.builder().source().build()).build()
}
