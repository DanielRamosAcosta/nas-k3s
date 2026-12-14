local u = import '../../utils.libsonnet';
local versions = import '../../versions.json';
local k = import 'github.com/grafana/jsonnet-libs/ksonnet-util/kausal.libsonnet';

{
  local deployment = k.apps.v1.deployment,
  local container = k.core.v1.container,
  local containerPort = k.core.v1.containerPort,
  local volumeMount = k.core.v1.volumeMount,

  new():: {
    deployment: deployment.new('deluge', replicas=1, containers=[
                  container.new('deluge', u.image(versions.deluge.image, versions.deluge.version)) +
                  container.withPorts([
                    containerPort.new('http', 8112),
                    containerPort.new('daemon', 58846),
                    containerPort.new('peer-tcp', 58946),
                    containerPort.newUDP('peer-udp', 58946),
                  ]) +
                  container.withEnv(
                    u.envVars.fromConfigMap(self.configEnv) +
                    [u.envVars.tz()]
                  ) +
                  container.withVolumeMounts([
                    volumeMount.new('config', '/config'),
                    volumeMount.new('data', '/data'),
                  ]) +
                  u.probes.http('/', 8112),
                ]) +
                deployment.spec.template.spec.withVolumes([
                  u.volume.fromHostPath('config', '/data/arr/deluge'),
                  u.volume.fromHostPath('data', '/cold-data/media'),
                ]),

    service: u.service.forWorkload(self.deployment),

    configEnv: u.configMap.forEnv(self.deployment, {
      PUID: '1000',
      PGID: '100',
      UMASK: '002',
      DELUGE_LOGLEVEL: 'info',
    }),
  },
}
