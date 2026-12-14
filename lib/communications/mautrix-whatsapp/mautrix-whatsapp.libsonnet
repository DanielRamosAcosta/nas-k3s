local u = import '../../utils.libsonnet';
local versions = import '../../versions.json';
local secrets = import 'communications/mautrix-whatsapp/mautrix-whatsapp.secrets.json';
local postgresSecrets = import 'databases/postgres/postgres.secrets.json';
local k = import 'github.com/grafana/jsonnet-libs/ksonnet-util/kausal.libsonnet';

local configTemplate = importstr './mautrix-whatsapp.config.yaml';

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

    deployment: deployment.new('matrix-mautrix-whatsapp', replicas=1, containers=[
                  container.new('matrix-mautrix-whatsapp', u.image(versions.mautrixWhatsapp.image, versions.mautrixWhatsapp.version)) +
                  // Bypass the image entrypoint, which needs a writable /data/config.yaml and a
                  // /data/registration.yaml (the registration is rendered by Synapse instead).
                  // -n/--no-update keeps the rendered config (and pickle_key) untouched.
                  container.withCommand(['/usr/bin/mautrix-whatsapp', '-n']) +
                  container.withPorts([containerPort.new('appservice', 29318)]) +
                  container.withVolumeMounts([
                    volumeMount.new('rendered', '/data/config.yaml') + volumeMount.withSubPath('config.yaml') + volumeMount.withReadOnly(true),
                  ]) +
                  u.probes.tcp(29318),
                ]) +
                deployment.spec.template.spec.withInitContainers([
                  container.new('render-config', u.image(versions.envsubst.image, versions.envsubst.version)) +
                  container.withCommand(['sh', '-c', 'envsubst < /templates/config.yaml > /output/config.yaml']) +
                  container.withEnv(
                    u.envVars.fromSealedSecret(this.sealedSecret) +
                    [u.envVars.fromSealedSecretKey('DB_PASSWORD', this.sealedSecretDb, 'USER_PASSWORD')] +
                    u.envVars.fromSealedSecret(appserviceTokensRef)
                  ) +
                  container.withVolumeMounts([
                    u.volumeMount.fromFile(this.configTemplate, '/templates'),
                    volumeMount.new('rendered', '/output'),
                  ]),
                ]) +
                deployment.spec.template.spec.withVolumes([
                  volume.fromEmptyDir('rendered'),
                  u.volume.fromConfigMap(this.configTemplate),
                ]) +
                // The entrypoint we bypass would su-exec to the image's UID 1337.
                deployment.spec.template.spec.securityContext.withRunAsUser(1337) +
                deployment.spec.template.spec.securityContext.withRunAsGroup(1337) +
                deployment.spec.template.spec.securityContext.withFsGroup(1337),

    service: u.service.forWorkload(self.deployment),

    configTemplate: u.configMap.forFile('matrix', 'config.yaml', configTemplate),

    sealedSecret: u.sealedSecret.forEnvNamed('matrix-mautrix-whatsapp-sealed-secret', secrets.mautrixWhatsapp),
    sealedSecretDb: u.sealedSecret.wide.forEnvNamed('matrix-mautrix-whatsapp-shared-sealed-secret', { USER_PASSWORD: postgresSecrets.userMautrixWhatsapp }),
  },
}
