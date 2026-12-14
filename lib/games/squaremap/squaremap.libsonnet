local u = import '../../utils.libsonnet';
local versions = import '../../versions.json';
local k = import 'github.com/grafana/jsonnet-libs/ksonnet-util/kausal.libsonnet';

local nginxConfContent = importstr './squaremap.nginx.conf';

{
  local deployment = k.apps.v1.deployment,
  local container = k.core.v1.container,
  local containerPort = k.core.v1.containerPort,
  local volume = k.core.v1.volume,
  local volumeMount = k.core.v1.volumeMount,

  new():: {
    local this = self,

    deployment: deployment.new('minecraft-squaremap', replicas=1, containers=[
                  container.new('nginx', u.image(versions.nginx.image, versions.nginx.version)) +
                  container.withPorts([containerPort.new('http', 80)]) +
                  container.withVolumeMounts([
                    volumeMount.new('html', '/usr/share/nginx/html', true),
                    u.volumeMount.fromFile(this.nginxConfig, '/etc/nginx/conf.d'),
                  ]) +
                  u.probes.http('/', 80),
                ]) +
                deployment.spec.template.spec.withVolumes([
                  u.volume.fromHostPath('html', '/data/minecraft/plugins/squaremap/web'),
                  u.volume.fromConfigMap(this.nginxConfig),
                ]),

    service: u.service.forWorkload(self.deployment),

    ingressRoute: u.ingressRoute.from(self.service, 'mcmap.danielramos.me'),

    nginxConfig: u.configMap.forFile('minecraft', 'default.conf', nginxConfContent),
  },
}
