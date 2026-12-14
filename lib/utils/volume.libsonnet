local k = import 'github.com/grafana/jsonnet-libs/ksonnet-util/kausal.libsonnet';

{
  fromConfigMap(configMap):: k.core.v1.volume.fromConfigMap(configMap.metadata.name, configMap.metadata.name),
  fromSealedSecret(sealedSecret):: k.core.v1.volume.fromSecret(sealedSecret.metadata.name, sealedSecret.metadata.name),
  // /data is app state the app owns (created on first deploy); /cold-data must already exist.
  fromHostPath(name, path, type=null)::
    local derived =
      if type != null then type
      else if std.startsWith(path, '/data/') then 'DirectoryOrCreate'
      else if std.startsWith(path, '/cold-data/') then 'Directory'
      else null;
    k.core.v1.volume.fromHostPath(name, path)
    + (if derived == null then {} else k.core.v1.volume.hostPath.withType(derived)),
}
