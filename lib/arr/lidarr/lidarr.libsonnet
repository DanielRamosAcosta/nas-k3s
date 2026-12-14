local u = import '../../utils.libsonnet';
local versions = import '../../versions.json';
local k = import 'github.com/grafana/jsonnet-libs/ksonnet-util/kausal.libsonnet';

{
  local deployment = k.apps.v1.deployment,
  local container = k.core.v1.container,
  local containerPort = k.core.v1.containerPort,
  local volumeMount = k.core.v1.volumeMount,

  new():: {
    deployment: deployment.new('lidarr', replicas=1, containers=[
                  container.new('lidarr', u.image(versions.lidarr.image, versions.lidarr.version)) +
                  container.withPorts([
                    containerPort.new('http', 8686),
                  ]) +
                  container.withEnv(
                    u.envVars.fromConfigMap(self.configEnv) +
                    [u.envVars.tz()]
                  ) +
                  container.withVolumeMounts([
                    volumeMount.new('config', '/config'),
                    volumeMount.new('data', '/data'),
                  ]) +
                  u.probes.http('/ping', 8686, host='localhost'),
                ]) +
                deployment.spec.template.spec.withVolumes([
                  u.volume.fromHostPath('config', '/data/arr/lidarr'),
                  u.volume.fromHostPath('data', '/cold-data/media'),
                ]),

    service: u.service.forWorkload(self.deployment),

    configEnv: u.configMap.forEnv(self.deployment, {
      PGID: '100',
      LIDARR__LOG__CONSOLEFORMAT: 'Clef',
    }),
  },
}
