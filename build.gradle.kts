plugins {
  kotlin("jvm") version "2.4.21"
  application
  id("com.diffplug.spotless") version "8.12.0"
}

repositories {
  mavenCentral()
}

dependencies {
  implementation(platform("io.fabric8:kubernetes-client-bom:8.0.0"))
  implementation("io.fabric8:kubernetes-model-core")
  implementation("io.fabric8:kubernetes-model-apps")
  implementation("io.fabric8:kubernetes-model-batch")
  implementation("io.fabric8:kubernetes-model-rbac")
  implementation("tools.jackson.module:jackson-module-kotlin:3.3.0")
  implementation("tools.jackson.dataformat:jackson-dataformat-yaml:3.3.0")
  implementation("org.yaml:snakeyaml:2.4")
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
