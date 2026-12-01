local u = import '../../utils.libsonnet';
local versions = import '../../versions.json';
local secrets = import 'communications/mautrix-whatsapp/mautrix-whatsapp.secrets.json';
local postgresSecrets = import 'databases/postgres/postgres.secrets.json';
local k = import 'github.com/grafana/jsonnet-libs/ksonnet-util/kausal.libsonnet';

local configTemplate = importstr './mautrix-whatsapp.config.yaml';
// Shared appservice registration template (single source of truth, owned by Synapse).
local registrationTemplate = importstr 'communications/synapse/synapse.registration.yaml';

{
  local deployment = k.apps.v1.deployment,
  local container = k.core.v1.container,
  local containerPort = k.core.v1.containerPort,
  local volume = k.core.v1.volume,
  local volumeMount = k.core.v1.volumeMount,

  // AS/HS tokens are owned by Synapse (SealedSecret matrix-whatsapp-appservice-sealed-secret).
  // Reference that Secret by name so the appservice tokens match on both sides.
  local appserviceTokensRef = {
    metadata: { name: 'matrix-whatsapp-appservice-sealed-secret' },
    spec: { encryptedData: { AS_TOKEN: '', HS_TOKEN: '' } },
  },

  new():: {
    local this = self,

    deployment: deployment.new('mautrix-whatsapp', replicas=1, containers=[
                  container.new('mautrix-whatsapp', u.image(versions.mautrixWhatsapp.image, versions.mautrixWhatsapp.version)) +
                  // Bypass the image entrypoint (which rewrites /data/config.yaml via yq).
                  // -n/--no-update keeps the rendered config (and pickle_key) untouched.
                  container.withCommand(['/usr/bin/mautrix-whatsapp', '-c', '/data/config.yaml', '-r', '/data/registration.yaml', '-n']) +
                  container.withPorts([containerPort.new('appservice', 29318)]) +
                  container.withVolumeMounts([
                    volumeMount.new('rendered', '/data/config.yaml') + volumeMount.withSubPath('config.yaml') + volumeMount.withReadOnly(true),
                    volumeMount.new('rendered', '/data/registration.yaml') + volumeMount.withSubPath('registration.yaml') + volumeMount.withReadOnly(true),
                  ]) +
                  u.probes.tcp(29318),
                ]) +
                deployment.spec.template.spec.withInitContainers([
                  container.new('render-config', u.image(versions.envsubst.image, versions.envsubst.version)) +
                  container.withCommand(['sh', '-c', 'envsubst < /templates/config.yaml > /output/config.yaml && envsubst < /templates/registration.yaml > /output/registration.yaml']) +
                  container.withEnv(
                    u.envVars.fromSealedSecret(this.sealedSecret) +
                    u.envVars.fromSealedSecret(this.sealedSecretDb) +
                    u.envVars.fromSealedSecret(appserviceTokensRef)
                  ) +
                  container.withVolumeMounts([
                    u.volumeMount.fromFile(this.configTemplate, '/templates'),
                    u.volumeMount.fromFile(this.registrationConfig, '/templates'),
                    volumeMount.new('rendered', '/output'),
                  ]),
                ]) +
                deployment.spec.template.spec.withVolumes([
                  volume.fromEmptyDir('rendered'),
                  u.volume.fromConfigMap(this.configTemplate),
                  u.volume.fromConfigMap(this.registrationConfig),
                ]) +
                deployment.spec.template.spec.withEnableServiceLinks(false),

    service: k.util.serviceFor(self.deployment),

    configTemplate: u.configMap.forFile('config.yaml', configTemplate),
    registrationConfig: u.configMap.forFile('registration.yaml', registrationTemplate),

    sealedSecret: u.sealedSecret.forEnvNamed('matrix-mautrix-whatsapp-sealed-secret', secrets.mautrixWhatsapp),
    sealedSecretDb: u.sealedSecret.wide.forEnvNamed('matrix-mautrix-whatsapp-shared-sealed-secret', { DB_PASSWORD: postgresSecrets.userMautrixWhatsapp }),
  },
}
