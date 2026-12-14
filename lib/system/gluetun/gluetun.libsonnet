local u = import '../../utils.libsonnet';
local versions = import '../../versions.json';
local k = import 'github.com/grafana/jsonnet-libs/ksonnet-util/kausal.libsonnet';
local secrets = import 'system/gluetun/gluetun.secrets.json';

{
  local deployment = k.apps.v1.deployment,
  local container = k.core.v1.container,
  local containerPort = k.core.v1.containerPort,

  new():: {
    deployment: deployment.new('gluetun', replicas=1, containers=[
                  container.new('gluetun', u.image(versions.gluetun.image, versions.gluetun.version)) +
                  container.securityContext.withPrivileged(true) +
                  container.withPorts([
                    containerPort.new('http-proxy', 8888),
                  ]) +
                  container.withEnv(
                    u.envVars.fromSealedSecret(self.sealedSecret) +
                    u.envVars.fromConfigMap(self.config)
                  ) +
                  u.probes.tcp(8888),
                ]) +
                // gluetun's DNS never answers the cluster search domains, so with the default
                // ndots:5 every external lookup first waits 3 x 2s timeouts on *.cluster.local.
                deployment.spec.template.spec.dnsConfig.withOptions([{ name: 'ndots', value: '1' }]) +
                deployment.spec.strategy.withType('Recreate'),

    service: u.service.forWorkload(self.deployment),

    config: u.configMap.forEnv(self.deployment, {
      VPN_SERVICE_PROVIDER: 'protonvpn',
      FREE_ONLY: 'on',
      HTTPPROXY: 'on',
    }),

    sealedSecret: u.sealedSecret.forEnv(self.deployment, secrets.gluetun),
  },
}
