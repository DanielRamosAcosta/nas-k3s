local u = import '../../utils.libsonnet';
local versions = import '../../versions.json';
local k = import 'github.com/grafana/jsonnet-libs/ksonnet-util/kausal.libsonnet';

{
  local deployment = k.apps.v1.deployment,
  local container = k.core.v1.container,
  local containerPort = k.core.v1.containerPort,

  new():: {
    deployment: deployment.new('laliga-proxy', replicas=1, containers=[
                  container.new('laliga-proxy', u.image(versions.laligaProxy.image, versions.laligaProxy.version)) +
                  container.withPorts([
                    containerPort.new('http-proxy', 8888),
                    containerPort.new('health', 9090),
                  ]) +
                  container.withEnv(u.envVars.fromConfigMap(self.config)) +
                  container.resources.withRequests({ cpu: '10m', memory: '16Mi' }) +
                  container.resources.withLimits({ cpu: '200m', memory: '64Mi' }) +
                  u.probes.http('/healthz', 9090),
                ]) +
                deployment.spec.strategy.withType('Recreate'),

    service: u.service.forWorkload(self.deployment),

    config: u.configMap.forEnv(self.deployment, {
      // When LaLiga is blocking, chain through gluetun's HTTP proxy (VPN egress).
      LALIGA_PROXY_UPSTREAM: 'gluetun.system.svc.cluster.local:8888',
      // hayahora.futbol monitors thousands of IPs per ISP; only consider the ones
      // that matter: our ISP and the Cloudflare range hosting api.radarr.video,
      // torrentio, etc. (~16-18/20 blocked during matches, 0/20 otherwise).
      LALIGA_PROXY_HAYAHORA_ISPS: 'Vodafone',
      LALIGA_PROXY_HAYAHORA_NETWORKS: '188.114.96.0/23',
    }),
  },
}
