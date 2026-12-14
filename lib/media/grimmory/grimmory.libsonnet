local u = import '../../utils.libsonnet';
local versions = import '../../versions.json';
local k = import 'github.com/grafana/jsonnet-libs/ksonnet-util/kausal.libsonnet';
local secrets = import 'media/grimmory/grimmory.secrets.json';
local logbackConfig = importstr './grimmory.logback-spring.xml';

{
  local deployment = k.apps.v1.deployment,
  local container = k.core.v1.container,
  local containerPort = k.core.v1.containerPort,
  local volume = k.core.v1.volume,
  local volumeMount = k.core.v1.volumeMount,

  new():: {
    deployment: deployment.new('grimmory', replicas=1, containers=[
      container.new('grimmory', u.image(versions.grimmory.image, versions.grimmory.version)) +
      container.withPorts([containerPort.new('http', 6060)]) +
      container.withEnv(
        u.envVars.fromConfigMap(self.configEnv) +
        [u.envVars.fromSealedSecretKey('DATABASE_PASSWORD', self.sealedSecret, 'USER_PASSWORD')] +
        [u.envVars.tz()],
      ) +
      container.withVolumeMounts([
        volumeMount.new('data', '/app/data'),
        volumeMount.new('books', '/books'),
        volumeMount.new('bookdrop', '/bookdrop'),
        u.volumeMount.fromFile(self.logbackConfiguration, '/config'),
      ]) +
      u.probes.withStartup.http('/api/v1/healthcheck', 6060) +
      { startupProbe+: { failureThreshold: 60 } },
    ]) + deployment.spec.template.spec.withVolumes([
      u.volume.fromHostPath('data', '/cold-data/grimmory/data'),
      u.volume.fromHostPath('books', '/cold-data/grimmory/books'),
      u.volume.fromHostPath('bookdrop', '/cold-data/grimmory/bookdrop'),
      u.injectFile(self.logbackConfiguration),
    ]),

    service: u.service.forWorkload(self.deployment),

    configEnv: u.configMap.forEnv(self.deployment, {
      DATABASE_HOST: 'mariadb.databases.svc.cluster.local',
      DATABASE_NAME: 'grimmory',
      DATABASE_USERNAME: 'grimmory',
      LOGGING_CONFIG: '/config/logback-spring.xml',
    }),

    sealedSecret: u.sealedSecret.wide.forEnvNamed('grimmory-shared-sealed-secret', secrets.shared),

    logbackConfiguration: u.configMap.forFile('grimmory', 'logback-spring.xml', logbackConfig),

    ingressRoute: u.ingressRoute.from(self.service, 'books.danielramos.me'),
  },
}
