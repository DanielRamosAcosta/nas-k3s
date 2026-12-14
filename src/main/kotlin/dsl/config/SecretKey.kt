package dsl.config

import dsl.sealedsecrets.SealedKey

/** One key of a Secret, checked to exist when it is named. */
class SecretKey internal constructor(val secret: SecretRef, val key: String)

operator fun SecretRef.get(key: SealedKey): SecretKey = get(key.key)

operator fun SecretRef.get(key: String): SecretKey {
  require(key in keys) { "Secret '$name' has no key '$key'" }
  return SecretKey(this, key)
}

/** The key of a Secret that holds only one. */
val SecretRef.single: SecretKey
  get() {
    require(keys.size == 1) { "Secret '$name' has keys $keys, not a single one" }
    return SecretKey(this, keys.single())
  }
