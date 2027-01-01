package dsl.sealedsecrets

interface SealedKey {
  val name: String
  val ciphertext: String

  val key: String
    get() = name
}
