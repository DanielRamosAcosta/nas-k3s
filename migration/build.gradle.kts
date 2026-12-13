// TODO: temporary Tanka → Kotlin golden-master tooling. Delete this directory (and its include in
// settings.gradle.kts) once the migration is done.
plugins {
  kotlin("jvm")
  application
  id("com.diffplug.spotless")
}

repositories { mavenCentral() }

dependencies { implementation("com.fasterxml.jackson.dataformat:jackson-dataformat-yaml:2.23.0") }

kotlin { jvmToolchain(25) }

application { mainClass.set("NormalizeManifestsKt") }

tasks.named("run") { mustRunAfter(":synth") }

spotless {
  kotlin { ktfmt("0.64") }
  kotlinGradle { ktfmt("0.64") }
}
