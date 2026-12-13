local tanka = import 'github.com/grafana/jsonnet-libs/tanka-util/main.libsonnet';
local u = import 'utils.libsonnet';

local helm = tanka.helm.new(std.thisFile);

{
  new():: helm.template('sealed-secrets', '../../../charts/sealed-secrets', {
    namespace: 'kube-system',
  }) + {
    service_sealed_secrets_metrics+: u.metrics('8081'),
  },
}
