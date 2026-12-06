package dsl

/** Lowercase DNS-1123 label: what Kubernetes accepts as a ConfigMap or volume name. */
internal fun toDnsLabel(name: String) = name.lowercase().replace('.', '-').replace('_', '-')
