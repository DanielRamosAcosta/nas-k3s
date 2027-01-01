package dsl

internal fun toDnsLabel(name: String) = name.lowercase().replace('.', '-').replace('_', '-')
