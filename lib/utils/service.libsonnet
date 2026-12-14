local k = import 'github.com/grafana/jsonnet-libs/ksonnet-util/kausal.libsonnet';

{
  forWorkload(workload):: k.util.serviceFor(workload, nameFormat='%(port)s'),
}
