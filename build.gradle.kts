plugins {
  kotlin("jvm") version "2.4.21"
  application
  id("com.diffplug.spotless") version "8.12.0"
}

repositories {
  mavenCentral()
}

dependencies {
  // 8.x moved to Jackson 3; 7.x shares the Jackson 2 the rest of the project uses.
  implementation(platform("io.fabric8:kubernetes-client-bom:7.9.0"))
  implementation("io.fabric8:kubernetes-model-core")
  implementation("io.fabric8:kubernetes-model-apps")
  implementation("io.fabric8:kubernetes-model-batch")
  implementation("io.fabric8:kubernetes-model-rbac")
  implementation("com.fasterxml.jackson.module:jackson-module-kotlin:2.23.0")
  implementation("com.fasterxml.jackson.dataformat:jackson-dataformat-yaml:2.23.0")
}

kotlin {
  jvmToolchain(25)
}

application {
  mainClass.set("MainKt")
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
