local u = import '../../utils.libsonnet';
local versions = import '../../versions.json';
local k = import 'github.com/grafana/jsonnet-libs/ksonnet-util/kausal.libsonnet';

local beetsConfig = import './beets.config.json';

{
  local deployment = k.apps.v1.deployment,
  local container = k.core.v1.container,
  local containerPort = k.core.v1.containerPort,
  local volumeMount = k.core.v1.volumeMount,

  new():: {
    deployment: deployment.new('beets', replicas=1, containers=[
                  container.new('beets', u.image(versions.beets.image, versions.beets.version)) +
                  container.withPorts([
                    containerPort.new('http', 8337),
                  ]) +
                  container.withEnv(
                    u.envVars.fromConfigMap(self.configEnv) +
                    [u.envVars.tz()]
                  ) +
                  container.withVolumeMounts([
                    volumeMount.new('config', '/config'),
                    volumeMount.new('music', '/music'),
                    u.volumeMount.fromFile(self.configFile, '/config'),
                  ]) +
                  u.probes.http('/', 8337),
                ]) +
                deployment.spec.template.spec.withVolumes([
                  u.volume.fromHostPath('config', '/data/beets/data'),
                  u.volume.fromHostPath('music', '/cold-data/media/music/library/all'),
                  u.volume.fromConfigMap(self.configFile),
                ]),

    service: u.service.forWorkload(self.deployment),

    configEnv: u.configMap.forEnv(self.deployment, {
      PUID: '1000',
      PGID: '100',
      UMASK: '002',
    }),

    configFile: u.configMap.forFile('beets', 'config.yaml', std.manifestYamlDoc(std.objectRemoveKey(beetsConfig, '$schema'))),
  },
}
