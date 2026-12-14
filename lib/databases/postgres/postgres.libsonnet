local u = import '../../utils.libsonnet';
local versions = import '../../versions.json';
local secrets = import 'databases/postgres/postgres.secrets.json';
local k = import 'github.com/grafana/jsonnet-libs/ksonnet-util/kausal.libsonnet';

{
  local statefulSet = k.apps.v1.statefulSet,
  local container = k.core.v1.container,
  local containerPort = k.core.v1.containerPort,
  local volume = k.core.v1.volume,
  local volumeMount = k.core.v1.volumeMount,
  local cronJob = k.batch.v1.cronJob,

  local dataVolumeName = 'data',

  local createUserMigration = importstr './postgres.create-user.sh',
  local createMonitoringUserMigration = importstr './postgres.create-monitoring-user.sh',
  local logicalDumpScript = importstr './postgres.logical-dump.sh',
  local logicalPruneScript = importstr './postgres.logical-prune.sh',
  local restoreScript = importstr './postgres.restore.sh',
  local backupsPath = '/backups',

  new():: {
    local this = self,
    local hostEnv(name) = k.core.v1.envVar.new(name, this.service.metadata.name),
    local logicalDirEnv = k.core.v1.envVar.new('LOGICAL_DIR', backupsPath + '/logical'),

    statefulSet: statefulSet.new('postgres', replicas=1, containers=[
      container.new('postgres', u.image(versions.postgres.image, versions.postgres.version)) +
      container.withPorts(
        [containerPort.new('postgres', 5432)]
      ) +
      container.withEnv(
        u.envVars.fromSealedSecret(self.sealedSecret)
      ) +
      container.withVolumeMounts([
        volumeMount.new(dataVolumeName, '/var/lib/postgresql/data'),
      ]) +
      u.probes.stateful.tcp(5432),
    ]) + statefulSet.spec.template.spec.withVolumes([
      volume.fromHostPath(dataVolumeName, '/data/postgres/data'),
    ]),

    service: u.service.forWorkload(self.statefulSet),

    sealedSecret: u.sealedSecret.wide.forEnv(self.statefulSet, secrets.postgres),

    userImmich: self.createUser('immich', secrets.userImmich, self.createUserMigration, self.sealedSecret),
    userAuthelia: self.createUser('authelia', secrets.userAuthelia, self.createUserMigration, self.sealedSecret),
    userSftpgo: self.createUser('sftpgo', secrets.userSftpgo, self.createUserMigration, self.sealedSecret),
    userGrafana: self.createUser('grafana', secrets.userGrafana, self.createUserMigration, self.sealedSecret),
    userInvidious: self.createUser('invidious', secrets.userInvidious, self.createUserMigration, self.sealedSecret),
    userFacturascripts: self.createUser('facturascripts', secrets.userFacturascripts, self.createUserMigration, self.sealedSecret),
    userCrowdsec: self.createUser('crowdsec', secrets.userCrowdsec, self.createUserMigration, self.sealedSecret),
    userWger: self.createUser('wger', secrets.userWger, self.createUserMigration, self.sealedSecret),
    userSynapse: self.createUser('synapse', secrets.userSynapse, self.createUserMigration, self.sealedSecret),
    userMautrixWhatsapp: self.createUser('mautrixwhatsapp', secrets.userMautrixWhatsapp, self.createUserMigration, self.sealedSecret),
    userSeerr: self.createUser('seerr', secrets.userSeerr, self.createUserMigration, self.sealedSecret),

    createUserMigration: u.configMap.forFile('postgres.create-user.sh', createUserMigration),

    // Rol 'monitoring' (GRANT pg_monitor) + BBDD 'monitoring' + tabla backup_log.
    // El password del rol se reutiliza como DATA_SOURCE_PASS del postgres-exporter.
    monitoringUserSecret: u.sealedSecret.forEnvNamed('postgres-monitoring-sealed-secret', secrets.monitoring),

    createMonitoringUserMigration: u.configMap.forFile('postgres.create-monitoring-user.sh', createMonitoringUserMigration),

    createMonitoringUserJob: k.batch.v1.job.new('postgres-create-monitoring-user') +
                             u.argocd.recreateOnChange +
                             k.batch.v1.job.spec.template.spec.withRestartPolicy('OnFailure') +
                             k.batch.v1.job.spec.template.spec.withContainers([
                               container.new('create-monitoring-user', u.image(versions.postgres.image, versions.postgres.version)) +
                               container.withCommand(['/bin/bash', '/mnt/scripts/postgres.create-monitoring-user.sh']) +
                               container.withEnv(
                                 [hostEnv('POSTGRES_HOST')] +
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

    // Backup scripts ConfigMaps
    logicalDumpScriptConfigMap: u.configMap.forFile('postgres.logical-dump.sh', logicalDumpScript),
    logicalPruneScriptConfigMap: u.configMap.forFile('postgres.logical-prune.sh', logicalPruneScript),
    restoreScriptConfigMap: u.configMap.forFile('postgres.restore.sh', restoreScript),

    // Logical Dump CronJob - runs daily at 1 AM (pg_dump per-DB, SQL + gzip)
    logicalDumpCron: cronJob.new(
                       name='postgres-logical-dump',
                       schedule='0 1 * * *',
                       containers=[
                         container.new('logical-dump', u.image(versions.postgres.image, versions.postgres.version)) +
                         container.withCommand(['/bin/bash', '/mnt/scripts/postgres.logical-dump.sh']) +
                         container.withEnv([
                           hostEnv('PGHOST'),
                           logicalDirEnv,
                           u.envVars.fromSealedSecretKey('PGPASSWORD', self.sealedSecret, 'POSTGRES_PASSWORD'),
                         ]) +
                         container.withVolumeMounts([
                           volumeMount.new('backups', backupsPath),
                           u.volumeMount.fromFile(self.logicalDumpScriptConfigMap, '/mnt/scripts'),
                         ]),
                       ]
                     ) +
                     cronJob.spec.jobTemplate.spec.template.spec.withRestartPolicy('OnFailure') +
                     cronJob.spec.withConcurrencyPolicy('Forbid') +
                     cronJob.spec.withFailedJobsHistoryLimit(3) +
                     cronJob.spec.jobTemplate.spec.template.spec.withVolumes([
                       volume.fromHostPath('backups', '/cold-data/postgres-backups'),
                       u.volume.fromConfigMap(self.logicalDumpScriptConfigMap),
                     ]),

    // Logical Prune CronJob - runs daily at 4 AM (GFS retention over logical dumps)
    logicalPruneCron: cronJob.new(
                        name='postgres-logical-prune',
                        schedule='0 4 * * *',
                        containers=[
                          container.new('logical-prune', u.image(versions.postgres.image, versions.postgres.version)) +
                          container.withCommand(['/bin/bash', '/mnt/scripts/postgres.logical-prune.sh']) +
                          container.withEnv([logicalDirEnv]) +
                          container.withVolumeMounts([
                            volumeMount.new('backups', backupsPath),
                            u.volumeMount.fromFile(self.logicalPruneScriptConfigMap, '/mnt/scripts'),
                          ]),
                        ]
                      ) +
                      cronJob.spec.jobTemplate.spec.template.spec.withRestartPolicy('OnFailure') +
                      cronJob.spec.withConcurrencyPolicy('Forbid') +
                      cronJob.spec.withFailedJobsHistoryLimit(3) +
                      cronJob.spec.jobTemplate.spec.template.spec.withVolumes([
                        volume.fromHostPath('backups', '/cold-data/postgres-backups'),
                        u.volume.fromConfigMap(self.logicalPruneScriptConfigMap),
                      ]),

    // Restore CronJob - SUSPENDED (molde reutilizable, nunca se ejecuta solo).
    // Se dispara a mano: kubectl -n databases create job restore-<db>-<latest|YYYYMMDD> --from=cronjob/postgres-restore
    restoreCron: cronJob.new(
                   name='postgres-restore',
                   schedule='0 0 31 2 *',  // 31-feb: fecha imposible (belt-and-suspenders sobre suspend)
                   containers=[
                     container.new('restore', u.image(versions.postgres.image, versions.postgres.version)) +
                     container.withCommand(['/bin/bash', '/mnt/scripts/postgres.restore.sh']) +
                     container.withEnv(
                       [hostEnv('PGHOST'), logicalDirEnv] +
                       [u.envVars.fromSealedSecretKey('PGPASSWORD', self.sealedSecret, 'POSTGRES_PASSWORD')] +
                       [{ name: 'POD_NAME', valueFrom: { fieldRef: { fieldPath: 'metadata.name' } } }]
                     ) +
                     container.withVolumeMounts([
                       volumeMount.new('backups', backupsPath),
                       u.volumeMount.fromFile(self.restoreScriptConfigMap, '/mnt/scripts'),
                     ]),
                   ]
                 ) +
                 cronJob.spec.withSuspend(true) +
                 cronJob.spec.jobTemplate.spec.template.spec.withRestartPolicy('Never') +
                 cronJob.spec.withConcurrencyPolicy('Forbid') +
                 cronJob.spec.withFailedJobsHistoryLimit(3) +
                 cronJob.spec.jobTemplate.spec.template.spec.withVolumes([
                   volume.fromHostPath('backups', '/cold-data/postgres-backups'),
                   u.volume.fromConfigMap(self.restoreScriptConfigMap),
                 ]),

    createUser(name, password, configMap, secret):: {
      migrationJob: k.batch.v1.job.new('postgres-create-user-' + name) +
                    u.argocd.recreateOnChange +
                    k.batch.v1.job.spec.template.spec.withRestartPolicy('OnFailure') +
                    k.batch.v1.job.spec.template.spec.withContainers([
                      container.new('create-user-' + name, u.image(versions.postgres.image, versions.postgres.version)) +
                      container.withCommand(['/bin/bash', '/mnt/scripts/postgres.create-user.sh']) +
                      container.withEnv(
                        [k.core.v1.envVar.new('USER_NAME', name), hostEnv('POSTGRES_HOST')] +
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
