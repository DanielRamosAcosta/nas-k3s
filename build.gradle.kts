plugins {
  kotlin("jvm") version "2.4.21"
  application
  id("com.diffplug.spotless") version "8.12.0"
  id("dev.detekt") version "2.0.0-alpha.8"
}

repositories {
  mavenCentral()
}

dependencies {
  implementation(platform("io.fabric8:kubernetes-client-bom:8.0.0"))
  implementation("io.fabric8:kubernetes-model-core")
  implementation("io.fabric8:kubernetes-model-apps")
  implementation("io.fabric8:kubernetes-model-batch")
  implementation("io.fabric8:kubernetes-model-networking")
  implementation("io.fabric8:kubernetes-model-rbac")
  implementation("tools.jackson.module:jackson-module-kotlin:3.3.1")
  implementation("tools.jackson.dataformat:jackson-dataformat-yaml:3.3.1")
  implementation("org.yaml:snakeyaml:2.7")

  testImplementation(platform("org.junit:junit-bom:6.1.3"))
  testImplementation("org.junit.jupiter:junit-jupiter")
  testRuntimeOnly("org.junit.platform:junit-platform-launcher")
  testImplementation("com.lemonappdev:konsist:1.0.0-beta.1")
}

kotlin {
  jvmToolchain(25)
}

application {
  mainClass.set("MainKt")
}

tasks.test { useJUnitPlatform() }

detekt {
  buildUponDefaultConfig = true
  config.setFrom("config/detekt.yml")
  baseline = file("config/detekt-baseline.xml")
}

tasks.register("synth") {
  group = "build"
  description = "Synthesizes the Kubernetes manifests into dist/<app>/"
  dependsOn("run")
}

spotless {
  kotlin {
    ktfmt("0.64")
  }
  kotlinGradle {
    ktfmt("0.64")
  }
}
