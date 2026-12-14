local u = import '../../utils.libsonnet';
local versions = import '../../versions.json';
local k = import 'github.com/grafana/jsonnet-libs/ksonnet-util/kausal.libsonnet';

local configuration = importstr './config.alloy';

{
  local daemonSet = k.apps.v1.daemonSet,
  local container = k.core.v1.container,
  local volume = k.core.v1.volume,
  local volumeMount = k.core.v1.volumeMount,
  local policyRule = k.rbac.v1.policyRule,

  new():: {
    daemonSet: daemonSet.new('alloy', containers=[
                 container.new('alloy', u.image(versions.alloy.image, versions.alloy.version)) +
                 container.withArgs([
                   'run',
                   '/etc/alloy/config.alloy',
                   '--server.http.listen-addr=0.0.0.0:12345',
                   '--storage.path=/var/lib/alloy/data',
                 ]) +
                 container.securityContext.withPrivileged(true) +
                 container.securityContext.withReadOnlyRootFilesystem(true) +
                 container.withVolumeMounts([
                   u.volumeMount.fromFile(self.configuration, '/etc/alloy'),
                   volumeMount.new('data', '/var/lib/alloy/data'),
                   volumeMount.new('log', '/host/var/log', true),
                   volumeMount.new('machine-id', '/etc/machine-id', true),
                 ]) +
                 u.probes.http('/-/ready', 12345),
               ]) +
               daemonSet.spec.template.metadata.withAnnotations({
                 'prometheus.io/scrape': 'true',
                 'prometheus.io/port': '12345',
               }) +
               daemonSet.spec.template.spec.withServiceAccountName('alloy') +
               daemonSet.spec.template.spec.withVolumes([
                 u.volume.fromConfigMap(self.configuration),
                 volume.fromHostPath('data', '/data/alloy') + volume.hostPath.withType('DirectoryOrCreate'),
                 volume.fromHostPath('log', '/var/log'),
                 volume.fromHostPath('machine-id', '/etc/machine-id') + volume.hostPath.withType('File'),
               ]),

    configuration: u.configMap.forFile('alloy', 'config.alloy', configuration),

    rbac: u.rbac('alloy', 'monitoring', rules=[
      policyRule.withApiGroups(['']) +
      policyRule.withResources(['pods']) +
      policyRule.withVerbs(['get', 'watch', 'list']),
    ]),
  },
}
