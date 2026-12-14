package dsl.config

/** A Kubernetes Secret, however it comes to exist (sealed, external…), and its keys. */
class SecretRef(val name: String, val keys: List<String>)
