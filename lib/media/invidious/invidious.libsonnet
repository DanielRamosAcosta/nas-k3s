local u = import '../../utils.libsonnet';
local versions = import '../../versions.json';
local postgresSecrets = import 'databases/postgres/postgres.secrets.json';
local k = import 'github.com/grafana/jsonnet-libs/ksonnet-util/kausal.libsonnet';
local secrets = import 'media/invidious/invidious.secrets.json';

local invidiousConfig = import './invidious.config.json';

{
  local deployment = k.apps.v1.deployment,
  local statefulSet = k.apps.v1.statefulSet,
  local container = k.core.v1.container,
  local containerPort = k.core.v1.containerPort,
  local volume = k.core.v1.volume,
  local volumeMount = k.core.v1.volumeMount,

  new():: {
    local this = self,

    deployment: deployment.new('invidious', replicas=1, containers=[
                  container.new('invidious', u.image(versions.invidious.image, versions.invidious.version)) +
                  container.withPorts([containerPort.new('http', 3000)]) +
                  container.withCommand(['sh', '-c', 'export INVIDIOUS_CONFIG="$(cat /merged-config/config.json)" && exec /invidious/invidious']) +
                  container.withVolumeMounts([
                    volumeMount.new('rendered', '/merged-config/config.json') + volumeMount.withSubPath('config.json') + volumeMount.withReadOnly(true),
                  ]) +
                  u.probes.tcp(3000),
                ]) +
                deployment.spec.template.spec.withInitContainers(
                  container.new('render-config', u.image(versions.envsubst.image, versions.envsubst.version)) +
                  container.withCommand(['sh', '-c', 'envsubst < /templates/config.json > /output/config.json']) +
                  container.withEnv(
                    u.envVars.fromSealedSecret(self.sealedSecret) +
                    u.envVars.fromSealedSecret(self.sealedSecretShared),
                  ) +
                  container.withVolumeMounts([
                    u.volumeMount.fromFile(self.invidiousConfigPublic, '/templates'),
                    volumeMount.new('rendered', '/output'),
                  ])
                ) +
                deployment.spec.template.spec.withVolumes([
                  volume.fromEmptyDir('rendered'),
                  u.volume.fromConfigMap(self.invidiousConfigPublic),
                ]) +
                deployment.spec.template.spec.withEnableServiceLinks(false),

    service: k.util.serviceFor(self.deployment),

    invidiousConfigPublic: u.configMap.forFile('config.json', std.manifestJsonEx(u.withoutSchema(invidiousConfig), '  ')),

    sealedSecret: u.sealedSecret.wide.forEnv(self.deployment, secrets.invidious),

    sealedSecretShared: u.sealedSecret.wide.forEnvNamed('invidious-shared-sealed-secret', {
      DB_PASSWORD: postgresSecrets.userInvidious,
    }),

    ingressRoute: u.ingressRoute.from(self.service, 'invidious.danielramos.me'),

    companionDeployment: deployment.new('invidious-companion', replicas=1, containers=[
                           container.new('invidious-companion', u.image(versions.invidiousCompanion.image, versions.invidiousCompanion.version)) +
                           container.withPorts([containerPort.new('http', 8282)]) +
                           container.withEnv(
                             u.envVars.fromSealedSecret(self.companion_sealed_secret)
                           ) +
                           container.withVolumeMounts([
                             volumeMount.new('youtubei-js', '/var/tmp/youtubei.js'),
                           ]) +
                           u.probes.tcp(8282),
                         ]) +
                         deployment.spec.template.spec.withVolumes([
                           volume.fromHostPath('youtubei-js', '/data/invidious/companion-cache') + volume.hostPath.withType('DirectoryOrCreate'),
                         ]) +
                         deployment.spec.template.spec.withEnableServiceLinks(false),

    companionService: k.util.serviceFor(self.companionDeployment),

    companion_sealed_secret: u.sealedSecret.forEnv(self.companionDeployment, secrets.companion),
  },
}
