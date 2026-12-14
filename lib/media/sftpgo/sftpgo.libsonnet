local u = import '../../utils.libsonnet';
local versions = import '../../versions.json';
local postgresSecrets = import 'databases/postgres/postgres.secrets.json';
local k = import 'github.com/grafana/jsonnet-libs/ksonnet-util/kausal.libsonnet';
local secrets = import 'media/sftpgo/sftpgo.secrets.json';

local sftpgoConfig = std.objectRemoveKey(import './sftpgo.config.json', '$schema');

{
  local deployment = k.apps.v1.deployment,
  local container = k.core.v1.container,
  local containerPort = k.core.v1.containerPort,
  local volume = k.core.v1.volume,
  local volumeMount = k.core.v1.volumeMount,

  new():: {
    deployment: deployment.new('sftpgo', replicas=1, containers=[
                  container.new('sftpgo', u.image(versions.sftpgo.image, versions.sftpgo.version)) +
                  container.withPorts([
                    containerPort.new('http', 8080),
                    containerPort.new('metrics', 9219),
                  ]) +
                  container.withEnv(
                    u.envVars.fromSealedSecret(self.sealedSecret) +
                    [u.envVars.fromSealedSecretKey('SFTPGO_DATA_PROVIDER__PASSWORD', self.sealedSecretShared, 'USER_PASSWORD')],
                  ) +
                  container.withVolumeMounts([
                    volumeMount.new('sftpgo', '/srv/sftpgo'),
                    u.volumeMount.fromFile(self.configuration, '/etc/sftpgo'),
                  ]) +
                  container.securityContext.withAllowPrivilegeEscalation(false) +
                  container.securityContext.capabilities.withDrop(['ALL']) +
                  container.securityContext.capabilities.withAdd(['CHOWN', 'DAC_OVERRIDE', 'FOWNER']) +
                  container.securityContext.seccompProfile.withType('RuntimeDefault') +
                  u.probes.http('/healthz', 8080),
                ]) +
                // Root so SFTPGo can chown uploads to each user's host uid (the Samba shares
                // force those same users); the capabilities above limit it to that.
                deployment.spec.template.spec.securityContext.withRunAsUser(0) +
                deployment.spec.template.spec.securityContext.withRunAsGroup(0) +
                deployment.spec.template.spec.securityContext.withFsGroup(0) +
                deployment.spec.template.spec.withVolumes([
                  u.volume.fromHostPath('sftpgo', '/cold-data/sftpgo/data'),
                  u.injectFile(self.configuration),
                ]),

    service: u.service.forWorkload(self.deployment) + u.metrics(port='9219', path='/metrics'),

    configuration: u.configMap.forFile('sftpgo', 'sftpgo.json', std.manifestJsonEx(sftpgoConfig, '  ')),

    sealedSecret: u.sealedSecret.forEnv(self.deployment, secrets.sftpgo),
    sealedSecretShared: u.sealedSecret.wide.forEnvNamed('sftpgo-shared-sealed-secret', { USER_PASSWORD: postgresSecrets.userSftpgo }),

    ingressRoute: u.ingressRoute.from(self.service, {
      '8080': 'cloud.danielramos.me',
    }),
  },
}
