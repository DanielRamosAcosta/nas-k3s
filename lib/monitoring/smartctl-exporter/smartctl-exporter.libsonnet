local u = import '../../utils.libsonnet';
local versions = import '../../versions.json';
local k = import 'github.com/grafana/jsonnet-libs/ksonnet-util/kausal.libsonnet';

{
  local daemonSet = k.apps.v1.daemonSet,
  local container = k.core.v1.container,
  local containerPort = k.core.v1.containerPort,
  local volume = k.core.v1.volume,
  local volumeMount = k.core.v1.volumeMount,

  new():: {
    daemonSet: daemonSet.new('smartctl-exporter', containers=[
                 container.new('smartctl-exporter', u.image(versions.smartctlExporter.image, versions.smartctlExporter.version)) +
                 container.withPorts(containerPort.new('metrics', 9633)) +
                 container.securityContext.withPrivileged(true) +
                 container.securityContext.withReadOnlyRootFilesystem(true) +
                 container.withVolumeMounts([
                   volumeMount.new('dev', '/dev'),
                   volumeMount.new('udev', '/run/udev', true),
                 ]) +
                 u.probes.tcp(9633),
               ]) +
               daemonSet.spec.template.spec.securityContext.withRunAsUser(0) +
               daemonSet.spec.template.spec.securityContext.withRunAsGroup(0) +
               daemonSet.spec.template.spec.withVolumes([
                 volume.fromHostPath('dev', '/dev') + volume.hostPath.withType('Directory'),
                 volume.fromHostPath('udev', '/run/udev') + volume.hostPath.withType('Directory'),
               ]),

    service: u.service.forWorkload(self.daemonSet) + u.metrics('9633'),
  },
}
