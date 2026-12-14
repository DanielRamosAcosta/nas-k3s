package dsl.sealedsecrets

/**
 * A key of a SealedSecret with its ciphertext, declared as an entry of an enum per secret: the code
 * names the key through the entry, which the compiler checks, instead of repeating its string.
 */
interface SealedKey {
  val name: String
  val ciphertext: String

  /** The key in the Secret: the entry's name, unless that key is no valid identifier. */
  val key: String
    get() = name
}
