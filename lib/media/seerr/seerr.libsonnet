local u = import '../../utils.libsonnet';
local versions = import '../../versions.json';
local postgresSecrets = import 'databases/postgres/postgres.secrets.json';
local k = import 'github.com/grafana/jsonnet-libs/ksonnet-util/kausal.libsonnet';

{
  local deployment = k.apps.v1.deployment,
  local container = k.core.v1.container,
  local containerPort = k.core.v1.containerPort,
  local volume = k.core.v1.volume,
  local volumeMount = k.core.v1.volumeMount,

  new():: {
    deployment: deployment.new('seerr', replicas=1, containers=[
                  container.new('seerr', u.image(versions.seerr.image, versions.seerr.version)) +
                  container.withPorts([containerPort.new('http', 5055)]) +
                  container.withEnv(
                    u.envVars.fromConfigMap(self.configEnv) +
                    [u.envVars.fromSealedSecretKey('DB_PASS', self.sealedSecretShared, 'USER_PASSWORD')] +
                    [u.envVars.tz()],
                  ) +
                  container.withVolumeMounts([volumeMount.new('config', '/app/config')]) +
                  container.securityContext.withAllowPrivilegeEscalation(false) +
                  container.securityContext.capabilities.withDrop(['ALL']) +
                  u.probes.withStartup.http('/api/v1/settings/public', 5055),
                ]) +
                deployment.spec.template.spec.withVolumes([
                  u.volume.fromHostPath('config', '/data/seerr'),
                ]),

    service: u.service.forWorkload(self.deployment),

    configEnv: u.configMap.forEnv(self.deployment, {
      DB_TYPE: 'postgres',
      DB_HOST: 'postgres.databases.svc.cluster.local',
      DB_USER: 'seerr',
    }),

    sealedSecretShared: u.sealedSecret.wide.forEnvNamed('seerr-shared-sealed-secret', {
      USER_PASSWORD: postgresSecrets.userSeerr,
    }),

    ingressRoute: u.ingressRoute.from(self.service, 'seerr.danielramos.me'),
  },
}
