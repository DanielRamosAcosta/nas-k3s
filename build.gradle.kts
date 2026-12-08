plugins {
  kotlin("jvm") version "2.4.21"
  application
  id("com.diffplug.spotless") version "8.12.0"
}

repositories {
  mavenCentral()
}

dependencies {
  implementation("org.cdk8s:cdk8s:2.70.129")
  implementation("org.cdk8s:cdk8s-plus-33:2.5.63")
  implementation("software.constructs:constructs:10.8.1")
  compileOnly("javax.annotation:javax.annotation-api:1.3.2")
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
  group = "cdk8s"
  description = "Synthesizes Kubernetes manifests into dist/"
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
