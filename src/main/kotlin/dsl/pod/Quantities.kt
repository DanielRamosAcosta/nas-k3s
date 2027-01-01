package dsl.pod

import io.fabric8.kubernetes.api.model.Quantity

val Int.m
  get() = Quantity("${this}m")

val Int.cores
  get() = Quantity("${this * 1000}m")

val Int.Mi
  get() = Quantity("${this}Mi")

val Int.Gi
  get() = Quantity("${this}Gi")
