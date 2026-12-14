local u = import '../../utils.libsonnet';
local versions = import '../../versions.json';
local secrets = import 'databases/mariadb/mariadb.secrets.json';
local k = import 'github.com/grafana/jsonnet-libs/ksonnet-util/kausal.libsonnet';

{
  local statefulSet = k.apps.v1.statefulSet,
  local container = k.core.v1.container,
  local containerPort = k.core.v1.containerPort,
  local volume = k.core.v1.volume,
  local volumeMount = k.core.v1.volumeMount,

  local dataVolumeName = 'config',

  local createUserMigration = importstr './mariadb.create-user.sh',
  local createMonitoringUserMigration = importstr './mariadb.create-monitoring-user.sh',

  new():: {
    local this = self,
    local hostEnv = k.core.v1.envVar.new('MYSQL_HOST', this.service.metadata.name),

    statefulSet: statefulSet.new('mariadb', replicas=1, containers=[
      container.new('mariadb', u.image(versions.mariadb.image, versions.mariadb.version)) +
      container.withPorts(
        [containerPort.new('mariadb', 3306)]
      ) +
      container.withEnv(
        [
          k.core.v1.envVar.new('PUID', '1000'),
          k.core.v1.envVar.new('PGID', '1000'),
        ] +
        u.envVars.fromSealedSecret(self.sealedSecret) +
        [u.envVars.tz()]
      ) +
      container.withVolumeMounts([
        volumeMount.new(dataVolumeName, '/config'),
      ]) +
      // A TCP probe opens and drops 3306 without a handshake every 10s; MariaDB counts each
      // one as a connection error and ends up blocking the node's own IP (max_connect_errors).
      u.probes.stateful.exec(['mariadb-admin', 'ping', '--silent']),
    ]) + statefulSet.spec.template.spec.withVolumes([
      volume.fromHostPath(dataVolumeName, '/data/mariadb/data'),
    ]),

    service: u.service.forWorkload(self.statefulSet),

    sealedSecret: u.sealedSecret.wide.forEnv(self.statefulSet, secrets.mariadb),

    userGrimmory: self.createUser('grimmory', secrets.userGrimmory, self.createUserMigration, self.sealedSecret),

    createUserMigration: u.configMap.forFile('mariadb.create-user.sh', createUserMigration),

    monitoringUserSecret: u.sealedSecret.forEnvNamed('mariadb-monitoring-sealed-secret', secrets.monitoring),

    createMonitoringUserMigration: u.configMap.forFile('mariadb.create-monitoring-user.sh', createMonitoringUserMigration),

    createMonitoringUserJob: k.batch.v1.job.new('mariadb-create-monitoring-user') +
                             u.argocd.recreateOnChange +
                             k.batch.v1.job.spec.template.spec.withRestartPolicy('OnFailure') +
                             k.batch.v1.job.spec.template.spec.withContainers([
                               container.new('create-monitoring-user', u.image(versions.mariadb.image, versions.mariadb.version)) +
                               container.withCommand(['/bin/bash', '/mnt/scripts/mariadb.create-monitoring-user.sh']) +
                               container.withEnv(
                                 [hostEnv] +
                                 u.envVars.fromSealedSecret(self.monitoringUserSecret) +
                                 u.envVars.fromSealedSecret(self.sealedSecret)
                               ) +
                               container.withVolumeMounts([
                                 u.volumeMount.fromFile(self.createMonitoringUserMigration, '/mnt/scripts'),
                               ]),
                             ]) +
                             k.batch.v1.job.spec.template.spec.withVolumes([
                               u.volume.fromConfigMap(self.createMonitoringUserMigration),
                             ]),

    createUser(name, password, configMap, secret):: {
      migrationJob: k.batch.v1.job.new('mariadb-create-user-' + name) +
                    u.argocd.recreateOnChange +
                    k.batch.v1.job.spec.template.spec.withRestartPolicy('OnFailure') +
                    k.batch.v1.job.spec.template.spec.withContainers([
                      container.new('create-user-' + name, u.image(versions.mariadb.image, versions.mariadb.version)) +
                      container.withCommand(['/bin/bash', '/mnt/scripts/mariadb.create-user.sh']) +
                      container.withEnv(
                        [k.core.v1.envVar.new('USER_NAME', name), hostEnv] +
                        u.envVars.fromSealedSecret(self.userSecret) +
                        u.envVars.fromSealedSecret(secret)
                      ) +
                      container.withVolumeMounts([
                        u.volumeMount.fromFile(configMap, '/mnt/scripts'),
                      ]),
                    ]) +
                    k.batch.v1.job.spec.template.spec.withVolumes([
                      u.volume.fromConfigMap(configMap),
                    ]),

      userSecret: u.sealedSecret.wide.forEnv(self.migrationJob, {
        USER_PASSWORD: password,
      }),
    },
  },
}
