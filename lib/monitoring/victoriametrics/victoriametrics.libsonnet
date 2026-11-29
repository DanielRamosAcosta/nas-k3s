local u = import '../../utils.libsonnet';
local versions = import '../../versions.json';
local secrets = import './victoriametrics.secrets.json';
local k = import 'github.com/grafana/jsonnet-libs/ksonnet-util/kausal.libsonnet';

{
  local statefulSet = k.apps.v1.statefulSet,
  local container = k.core.v1.container,
  local containerPort = k.core.v1.containerPort,
  local volume = k.core.v1.volume,
  local volumeMount = k.core.v1.volumeMount,
  local policyRule = k.rbac.v1.policyRule,

  local dataVolumeName = 'victoria-metrics-data',

  local configuration = importstr './victoriametrics.yml',

  new():: {
    statefulSet: statefulSet.new('victoriametrics', replicas=1, containers=[
                   container.new('victoriametrics', u.image(versions.victoriametrics.image, versions.victoriametrics.version)) +
                   container.withArgs([
                     '-promscrape.config=/etc/victoriametrics/victoriametrics.yml',
                     '-storageDataPath=/victoria-metrics-data',
                     '-retentionPeriod=100y',
                     '-downsampling.period=90d:1m',
                     '-downsampling.period=360d:5m',
                     '-licenseFile=/etc/vm-license/vm-license',
                   ]) +
                   container.withPorts([
                     containerPort.new('http', 8428),
                   ]) +
                   container.withVolumeMounts([
                     volumeMount.new(dataVolumeName, '/victoria-metrics-data'),
                     u.volumeMount.fromFile(self.configuration, '/etc/victoriametrics'),
                     u.volumeMount.fromSealedSecretFile(self.sealedSecretLicense, '/etc/vm-license'),
                   ]) +
                   u.probes.withStartup.http('/-/healthy', 8428),
                 ]) +
                 statefulSet.spec.template.spec.withServiceAccount('victoriametrics') +
                 statefulSet.spec.template.spec.withVolumes([
                   u.injectFile(self.configuration),
                   u.volume.fromSealedSecret(self.sealedSecretLicense),
                   volume.fromHostPath(dataVolumeName, '/data/victoriametrics/data'),
                 ]),

    service: k.util.serviceFor(self.statefulSet) + u.metrics(port='8428'),

    configuration: u.configMap.forFile('victoriametrics.yml', configuration),

    sealedSecretLicense: u.sealedSecret.forFile('vm-license', secrets.victoriametrics.LICENSE) + { metadata+: { name: 'victoriametrics-license-sealed-secret' } },

    rbac: u.rbac('victoriametrics', 'monitoring', rules=[
      policyRule.withApiGroups(['']) +
      policyRule.withResources(['nodes', 'nodes/proxy', 'services', 'endpoints', 'pods']) +
      policyRule.withVerbs(['get', 'watch', 'list']),
      policyRule.withNonResourceURLs('/metrics') +
      policyRule.withVerbs(['get']),
    ]),
  },
}
