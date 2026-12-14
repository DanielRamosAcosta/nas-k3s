// TODO: temporary Tanka → Kotlin normalization for scripts/golden-master.sh. Delete this directory
// (and its include in
// settings.gradle.kts) once the migration is done.
plugins {
  kotlin("jvm")
  application
  id("com.diffplug.spotless")
}

repositories { mavenCentral() }

dependencies { implementation("tools.jackson.dataformat:jackson-dataformat-yaml:3.3.0") }

kotlin { jvmToolchain(25) }

application { mainClass.set("NormalizeManifestsKt") }

tasks.named("run") { mustRunAfter(":synth") }

spotless {
  kotlin { ktfmt("0.64") }
  kotlinGradle { ktfmt("0.64") }
}
