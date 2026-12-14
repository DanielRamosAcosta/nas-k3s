local u = import '../../utils.libsonnet';
local versions = import '../../versions.json';
local k = import 'github.com/grafana/jsonnet-libs/ksonnet-util/kausal.libsonnet';
local secrets = import 'media/navidrome/navidrome.secrets.json';

{
  local deployment = k.apps.v1.deployment,
  local service = k.core.v1.service,
  local container = k.core.v1.container,
  local containerPort = k.core.v1.containerPort,
  local volume = k.core.v1.volume,
  local volumeMount = k.core.v1.volumeMount,

  new():: {
    deployment: deployment.new('navidrome', replicas=1, containers=[
                  container.new('navidrome', u.image(versions.navidrome.image, versions.navidrome.version)) +
                  container.withPorts(
                    [containerPort.new('http', 4533)]
                  ) +
                  container.withEnv(
                    u.envVars.fromConfigMap(self.configEnv) +
                    u.envVars.fromSealedSecret(self.sealedSecret)
                  ) +
                  container.withVolumeMounts([
                    volumeMount.new('library', '/library', true),
                    volumeMount.new('data', '/data'),
                  ]) +
                  u.probes.http('/ping', 4533),
                ]) +
                deployment.spec.template.spec.withVolumes([
                  u.volume.fromHostPath('library', '/cold-data/media/music/library'),
                  u.volume.fromHostPath('data', '/data/navidrome/data'),
                ]),

    service: u.service.forWorkload(self.deployment) + u.metrics(port='4533'),

    configEnv: u.configMap.forEnv(self.deployment, {
      ND_BASEURL: 'https://music.danielramos.me',
      ND_ENABLETRANSCODINGCONFIG: 'true',
      ND_PROMETHEUS_ENABLED: 'true',
    }),

    sealedSecret: u.sealedSecret.forEnv(self.deployment, secrets.navidrome),

    ingressRoute: u.ingressRoute.from(self.service, 'music.danielramos.me'),
  },
}
