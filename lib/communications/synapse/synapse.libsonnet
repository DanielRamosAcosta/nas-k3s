local u = import '../../utils.libsonnet';
local versions = import '../../versions.json';
local secrets = import 'communications/synapse/synapse.secrets.json';
local postgresSecrets = import 'databases/postgres/postgres.secrets.json';
local k = import 'github.com/grafana/jsonnet-libs/ksonnet-util/kausal.libsonnet';

local homeserverConfig = importstr './synapse.homeserver.yaml';
local registrationTemplate = importstr './synapse.registration.yaml';

{
  local deployment = k.apps.v1.deployment,
  local container = k.core.v1.container,
  local containerPort = k.core.v1.containerPort,
  local envVar = k.core.v1.envVar,
  local volume = k.core.v1.volume,
  local volumeMount = k.core.v1.volumeMount,

  new():: {
    local this = self,

    deployment: deployment.new('matrix-synapse', replicas=1, containers=[
                  container.new('matrix-synapse', u.image(versions.synapse.image, versions.synapse.version)) +
                  container.withEnv([
                    { name: 'SYNAPSE_CONFIG_PATH', value: '/config/homeserver.yaml' },
                    envVar.fromSecretRef('PGPASSWORD', this.sealedSecretDb.metadata.name, 'SYNAPSE_DB_PASSWORD'),
                  ]) +
                  container.withPorts([
                    containerPort.new('http', 8008),
                    containerPort.new('metrics', 9090),
                  ]) +
                  container.withVolumeMounts([
                    u.volumeMount.fromFile(this.homeserverConfig, '/config'),
                    volumeMount.new(this.secretFiles.metadata.name, '/secrets'),
                    u.volumeMount.fromSealedSecretFile(this.signingKey, '/keys'),
                    volumeMount.new('rendered', '/appservice/registration.yaml') + volumeMount.withSubPath('registration.yaml') + volumeMount.withReadOnly(true),
                    volumeMount.new('media', '/media'),
                  ]) +
                  u.probes.withStartup.http('/_matrix/client/versions', 8008),
                ]) +
                deployment.spec.template.spec.withInitContainers([
                  container.new('render-config', u.image(versions.envsubst.image, versions.envsubst.version)) +
                  container.withCommand(['sh', '-c', 'envsubst < /templates/registration.yaml > /output/registration.yaml']) +
                  container.withEnv(u.envVars.fromSealedSecret(this.appserviceSecret)) +
                  container.withVolumeMounts([
                    u.volumeMount.fromFile(this.registrationTemplate, '/templates'),
                    volumeMount.new('rendered', '/output'),
                  ]),
                ]) +
                deployment.spec.template.spec.withVolumes([
                  u.volume.fromConfigMap(this.homeserverConfig),
                  u.volume.fromSealedSecret(this.secretFiles),
                  u.volume.fromSealedSecret(this.signingKey),
                  volume.fromEmptyDir('rendered'),
                  volume.fromHostPath('media', '/cold-data/synapse/media'),
                  u.volume.fromConfigMap(this.registrationTemplate),
                ]),

    service: k.util.serviceFor(self.deployment) + u.metrics(port='9090', path='/metrics'),

    ingressRoute: u.ingressRoute.from(self.service, 'matrix.danielramos.me'),

    homeserverConfig: u.configMap.forFile('homeserver.yaml', homeserverConfig),
    registrationTemplate: u.configMap.forFile('registration.yaml', registrationTemplate),

    secretFiles: u.sealedSecret.forEnvNamed('matrix-synapse-sealed-secret', secrets.synapseSecrets),
    signingKey: u.sealedSecret.forFile('signing.key', secrets.signingKey) + { metadata+: { name: 'matrix-signing-key-sealed-secret' } },
    sealedSecretDb: u.sealedSecret.wide.forEnvNamed('matrix-synapse-shared-sealed-secret', { SYNAPSE_DB_PASSWORD: postgresSecrets.userSynapse }),
    appserviceSecret: u.sealedSecret.forEnvNamed('matrix-whatsapp-appservice-sealed-secret', secrets.whatsappAppservice),
  },
}
