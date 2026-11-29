local k = import 'github.com/grafana/jsonnet-libs/ksonnet-util/kausal.libsonnet';

{
  timezone:: 'Atlantic/Canary',

  local extractConfig(configMapName, keys) = [
    k.core.v1.envVar.withName(key) +
    k.core.v1.envVar.valueFrom.configMapKeyRef.withKey(key) +
    k.core.v1.envVar.valueFrom.configMapKeyRef.withName(configMapName)
    for key in keys
  ],

  local secretRef(secretName, key) = k.core.v1.envVar.fromSecretRef(key, secretName, key),

  local extractSecrets(secretName, keys) = [
    secretRef(secretName, key)
    for key in keys
  ],

  fromConfigMap(configMap):: extractConfig(configMap.metadata.name, std.objectFieldsAll(configMap.data)),
  fromSealedSecret(sealedSecret):: extractSecrets(sealedSecret.metadata.name, std.objectFields(sealedSecret.spec.encryptedData)),
  fromSealedSecretKey(envName, sealedSecret, key)::
    assert std.objectHas(sealedSecret.spec.encryptedData, key) : 'SealedSecret %s has no key %s' % [sealedSecret.metadata.name, key];
    k.core.v1.envVar.fromSecretRef(envName, sealedSecret.metadata.name, key),
  tz():: k.core.v1.envVar.new('TZ', self.timezone),
}
