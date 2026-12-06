package namespaces

/** Owner of the media library on the NAS: user 1000, group `users`. */
object MediaOwner {
  const val UID = 1000
  const val GID = 100

  /** How linuxserver.io-style images (and the Servarr apps) take their owner. */
  val linuxServerEnv = arrayOf("PUID" to UID, "PGID" to GID, "UMASK" to "002")
}
