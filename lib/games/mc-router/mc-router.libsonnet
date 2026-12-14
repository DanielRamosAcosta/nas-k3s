local u = import '../../utils.libsonnet';
local versions = import '../../versions.json';
local k = import 'github.com/grafana/jsonnet-libs/ksonnet-util/kausal.libsonnet';

{
  local deployment = k.apps.v1.deployment,
  local container = k.core.v1.container,
  local containerPort = k.core.v1.containerPort,
  local service = k.core.v1.service,
  local serviceAccount = k.core.v1.serviceAccount,
  local role = k.rbac.v1.role,
  local roleBinding = k.rbac.v1.roleBinding,

  new():: {
    serviceAccount: serviceAccount.new('minecraft-router'),

    role: role.new('minecraft-router') +
          role.withRules([
            { apiGroups: [''], resources: ['services'], verbs: ['list', 'watch'] },
            { apiGroups: ['apps'], resources: ['statefulsets'], verbs: ['list', 'watch'] },
            {
              apiGroups: ['apps'],
              resources: ['statefulsets', 'statefulsets/scale'],
              verbs: ['get', 'update', 'patch'],
              resourceNames: ['minecraft'],
            },
          ]),

    roleBinding: roleBinding.new('minecraft-router') +
                 roleBinding.roleRef.withApiGroup('rbac.authorization.k8s.io') +
                 roleBinding.roleRef.withKind('Role') +
                 roleBinding.roleRef.withName('minecraft-router') +
                 roleBinding.withSubjects([
                   { kind: 'ServiceAccount', name: 'minecraft-router', namespace: 'games' },
                 ]),

    deployment: deployment.new('minecraft-router', replicas=1, containers=[
                  container.new('minecraft-router', u.image(versions.mcRouter.image, versions.mcRouter.version)) +
                  container.withPorts([containerPort.new('minecraft', 25565)]) +
                  container.withArgs([
                    '--in-kube-cluster',
                    '--auto-scale-up',
                    '--auto-scale-down',
                    '--auto-scale-down-after=1h',
                    '--auto-scale-asleep-motd=Servidor dormido — conéctate para despertarlo',
                    '--auto-scale-loading-motd=Arrancando el servidor, reconéctate en unos segundos',
                  ]) +
                  container.withEnv([
                    k.core.v1.envVar.fromFieldPath('KUBE_NAMESPACE', 'metadata.namespace'),
                  ]) +
                  {
                    securityContext: {
                      runAsNonRoot: true,
                      readOnlyRootFilesystem: true,
                      allowPrivilegeEscalation: false,
                      capabilities: { drop: ['ALL'] },
                      seccompProfile: { type: 'RuntimeDefault' },
                    },
                  } +
                  u.probes.tcp(25565),
                ]) +
                deployment.spec.template.spec.withServiceAccountName('minecraft-router'),

    service: u.service.forWorkload(self.deployment) +
             service.spec.withType('LoadBalancer'),
  },
}
