local u = import '../../utils.libsonnet';
local versions = import '../../versions.json';
local secrets = import 'arr/norznab/norznab.secrets.json';
local k = import 'github.com/grafana/jsonnet-libs/ksonnet-util/kausal.libsonnet';

{
  local deployment = k.apps.v1.deployment,
  local container = k.core.v1.container,
  local containerPort = k.core.v1.containerPort,

  new():: {
    deployment: deployment.new('norznab', replicas=1, containers=[
                  container.new('norznab', u.image(versions.norznab.image, versions.norznab.version)) +
                  container.withPorts([
                    containerPort.new('http', 3000),
                  ]) +
                  container.withEnv(
                    u.envVars.fromSealedSecret(self.sealedSecret) +
                    u.envVars.fromConfigMap(self.config)
                  ) +
                  u.probes.tcp(3000),
                ]) +
                deployment.spec.strategy.withType('Recreate'),

    service: u.service.forWorkload(self.deployment),

    config: u.configMap.forEnv(self.deployment, {
      DON_TORRENT_BASE_URL: 'https://dontorrent.bargains',
      FALLBACK_PROXY_URL: 'http://laliga-proxy.arr.svc.cluster.local:8888',
      ROUTE_ADVISOR_URL: 'http://laliga-proxy.arr.svc.cluster.local:9090',
      // Valkey DBs 0-4 are taken by immich, argocd and wger.
      REDIS_URL: 'redis://valkey.databases.svc.cluster.local:6379/5',
    }),

    sealedSecret: u.sealedSecret.forEnv(self.deployment, secrets.norznab),
  },
}
