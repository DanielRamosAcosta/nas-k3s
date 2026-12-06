local u = import '../../utils.libsonnet';
local versions = import '../../versions.json';
local k = import 'github.com/grafana/jsonnet-libs/ksonnet-util/kausal.libsonnet';

local slskdConfig = import './slskd.config.json';
local secrets = import 'arr/slskd/slskd.secrets.json';

{
  local deployment = k.apps.v1.deployment,
  local container = k.core.v1.container,
  local containerPort = k.core.v1.containerPort,
  local volumeMount = k.core.v1.volumeMount,

  new():: {
    deployment: deployment.new('slskd', replicas=1, containers=[
                  container.new('slskd', u.image(versions.slskd.image, versions.slskd.version)) +
                  container.withPorts([
                    containerPort.new('http', 5030),
                    containerPort.new('https', 5031),
                    containerPort.new('slsk', 50300),
                  ]) +
                  container.withEnv(
                    u.envVars.fromConfigMap(self.configEnv) +
                    u.envVars.fromSealedSecret(self.sealedSecret) +
                    [u.envVars.tz()]
                  ) +
                  container.withVolumeMounts([
                    volumeMount.new('app', '/app'),
                    volumeMount.new('music', '/music'),
                    volumeMount.new('downloads', '/downloads'),
                    volumeMount.new('incomplete', '/incomplete'),
                    u.volumeMount.fromFile(self.configFile, '/app'),
                  ]) +
                  u.probes.withStartup.http('/health', 5030),
                ]) +
                deployment.spec.template.spec.securityContext.withRunAsUser(1000) +
                deployment.spec.template.spec.securityContext.withRunAsGroup(100) +
                deployment.spec.template.spec.withVolumes([
                  u.volume.fromHostPath('app', '/data/arr/slskd'),
                  u.volume.fromHostPath('music', '/cold-data/media/music/library/all'),
                  u.volume.fromHostPath('downloads', '/cold-data/media/music/downloads'),
                  u.volume.fromHostPath('incomplete', '/cold-data/media/music/incomplete'),
                  u.volume.fromConfigMap(self.configFile),
                ]),

    service: k.util.serviceFor(self.deployment),

    configEnv: u.configMap.forEnv(self.deployment, {
      SLSKD_REMOTE_CONFIGURATION: 'false',
      SLSKD_SHARED_DIR: '/music',
    }),

    sealedSecret: u.sealedSecret.forEnv(self.deployment, secrets.slskd),

    configFile: u.configMap.forFile('slskd.yml', std.manifestYamlDoc(u.withoutSchema(slskdConfig))),
  },
}
