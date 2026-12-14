package dsl.pod

import io.fabric8.kubernetes.api.model.Quantity

/** Millicores. */
val Int.m
  get() = Quantity("${this}m")

/** Whole cores, written in millicores. */
val Int.cores
  get() = Quantity("${this * 1000}m")

val Int.Mi
  get() = Quantity("${this}Mi")

val Int.Gi
  get() = Quantity("${this}Gi")
