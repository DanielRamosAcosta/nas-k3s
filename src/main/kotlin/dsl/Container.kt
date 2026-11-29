package dsl

import imports.k8s.Container
import imports.k8s.ContainerPort
import imports.k8s.EnvVar
import imports.k8s.EnvVarSource
import imports.k8s.ObjectFieldSelector
import imports.k8s.Probe
import imports.k8s.SecretKeySelector
import imports.k8s.SecurityContext
import imports.k8s.VolumeMount

data class NamedPort(val name: String, val number: Int)

internal class MountPoint(val volume: Volume, val path: String, val subPath: String? = null)

@K8sDsl
class ContainerScope internal constructor(internal val name: String, private val image: String) {
  var imagePullPolicy = "IfNotPresent"

  internal val ports = mutableListOf<NamedPort>()
  private var command: List<String>? = null
  private var args: List<String>? = null
  private val env = mutableListOf<EnvVar>()
  internal val mounts = mutableListOf<MountPoint>()
  private var securityContext: SecurityContext? = null
  private var readiness: Probe? = null
  private var liveness: Probe? = null
  private var startup: Probe? = null

  fun Command(vararg command: String) {
    this.command = command.toList()
  }

  fun Args(vararg args: String) {
    this.args = args.toList()
  }

  fun Port(number: Int) = Port(name, number)

  fun Port(name: String, number: Int) {
    ports += NamedPort(name, number)
  }

  fun Env(name: String, value: String) {
    env += EnvVar.builder().name(name).value(value).build()
  }

  fun Env(secret: SealedSecretRef) {
    env += secret.keys.map { key -> secretEnv(key, secret, key) }
  }

  private fun secretEnv(name: String, secret: SealedSecretRef, key: String): EnvVar =
      EnvVar.builder()
          .name(name)
          .valueFrom(
              EnvVarSource.builder()
                  .secretKeyRef(SecretKeySelector.builder().name(secret.name).key(key).build())
                  .build()
          )
          .build()

  fun Env(name: String, secret: SealedSecretRef, key: String) {
    require(key in secret.keys) { "Secret '${secret.name}' has no key '$key'" }
    env += secretEnv(name, secret, key)
  }

  fun PodNameEnv() {
    env +=
        EnvVar.builder()
            .name("POD_NAME")
            .valueFrom(
                EnvVarSource.builder()
                    .fieldRef(ObjectFieldSelector.builder().fieldPath("metadata.name").build())
                    .build()
            )
            .build()
  }

  fun Mount(volume: Volume, path: String) {
    mounts += MountPoint(volume, path)
  }

  fun MountFile(configMap: ConfigMapRef, directory: String) {
    mounts +=
        MountPoint(configMap.asVolume(), "$directory/${configMap.fileName}", configMap.fileName)
  }

  fun RunScript(script: ConfigMapRef, shell: String = "/bin/bash") {
    MountFile(script, "/mnt/scripts")
    Command(shell, "/mnt/scripts/${script.fileName}")
  }

  fun RunAs(user: Int, group: Int) {
    securityContext = SecurityContext.builder().runAsUser(user).runAsGroup(group).build()
  }

  fun Readiness(action: ProbeAction) {
    readiness = readinessProbe(action)
  }

  fun Liveness(action: ProbeAction) {
    liveness = livenessProbe(action)
  }

  fun Startup(action: ProbeAction) {
    startup = startupProbe(action)
  }

  fun StandardProbes(action: ProbeAction) {
    Readiness(action)
    Liveness(action)
  }

  fun ProbesWithStartup(action: ProbeAction) {
    Readiness(action)
    Liveness(action)
    Startup(action)
  }

  /** No liveness probe: a database must never be killed for being slow to answer. */
  fun StatefulProbes(action: ProbeAction) {
    Readiness(action)
    Startup(action)
  }

  internal fun build(volumeName: (Volume) -> String): Container =
      Container.builder()
          .name(name)
          .image(image)
          .imagePullPolicy(imagePullPolicy)
          .command(command)
          .args(args)
          .env(env.ifEmpty { null })
          .ports(
              ports
                  .map { ContainerPort.builder().name(it.name).containerPort(it.number).build() }
                  .ifEmpty { null }
          )
          .volumeMounts(
              mounts
                  .map {
                    VolumeMount.builder()
                        .name(volumeName(it.volume))
                        .mountPath(it.path)
                        .subPath(it.subPath)
                        .build()
                  }
                  .ifEmpty { null }
          )
          .securityContext(securityContext)
          .readinessProbe(readiness)
          .livenessProbe(liveness)
          .startupProbe(startup)
          .build()
}
