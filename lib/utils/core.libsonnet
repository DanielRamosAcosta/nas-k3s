{
  image(name, version):: name + ':' + version,

  local reloaderKinds = std.set(['DaemonSet', 'Deployment', 'StatefulSet']),
  local podTemplateKinds = std.set(['DaemonSet', 'Deployment', 'Job', 'StatefulSet']),

  local isHelmRendered(res) =
    std.get(std.get(res.metadata, 'labels', {}), 'app.kubernetes.io/managed-by') == 'Helmraiser',

  local withoutServiceLinks(res) =
    local podSpec = { enableServiceLinks: false };
    if !std.objectHas(res, 'kind') || isHelmRendered(res) then {}
    else if std.setMember(res.kind, podTemplateKinds) then
      { spec+: { template+: { spec+: podSpec } } }
    else if res.kind == 'CronJob' then
      { spec+: { jobTemplate+: { spec+: { template+: { spec+: podSpec } } } } }
    else {},

  // ksonnet-util's constructors pin values that are already the Kubernetes defaults
  // (except minReadySeconds: 10, which we drop on purpose); keep manifests to what we decide.
  local withoutInheritedDefaults(res) =
    local without(obj, keys) = { [k]: obj[k] for k in std.objectFields(obj) if !std.member(keys, k) };
    local containers(list) = [without(c, ['imagePullPolicy']) for c in list];
    local podSpec(spec) =
      spec
      { containers: containers(spec.containers) }
      + (if std.objectHas(spec, 'initContainers') then { initContainers: containers(spec.initContainers) } else {});
    local withPodSpec(template) = template { spec: podSpec(template.spec) };
    local workloadSpec(spec) =
      local defaultStrategy = std.get(spec, 'updateStrategy') == { type: 'RollingUpdate' };
      without(spec, ['minReadySeconds', 'revisionHistoryLimit'] + (if defaultStrategy then ['updateStrategy'] else []))
      + { template: withPodSpec(spec.template) };
    if !std.objectHas(res, 'kind') || isHelmRendered(res) then res
    else if std.setMember(res.kind, reloaderKinds) then res { spec: workloadSpec(res.spec) }
    else if res.kind == 'Job' then res { spec: res.spec { template: withPodSpec(res.spec.template) } }
    else if res.kind == 'CronJob' then
      res { spec: res.spec { jobTemplate: res.spec.jobTemplate { spec: res.spec.jobTemplate.spec { template: withPodSpec(res.spec.jobTemplate.spec.template) } } } }
    else res,

  labelApp(appName, resources)::
    local recurse(appName, res) = {
      [key]:
        local val = res[key];
        if std.isObject(val) && std.objectHas(val, 'metadata') then
          withoutInheritedDefaults(
            val { metadata+: { labels+: { app: appName } } }
            + (
              if std.objectHas(val, 'kind') && std.setMember(val.kind, reloaderKinds) then
                { spec+: { template+: { metadata+: { annotations+: {
                  'reloader.stakater.com/auto': 'true',
                } } } } }
              else
                {}
            )
            + withoutServiceLinks(val)
          )
        else if std.isObject(val) then
          recurse(appName, val)
        else
          val
      for key in std.objectFields(res)
    };
    recurse(appName, resources),

  kebabCase(name)::
    local chars = std.stringChars(name);
    std.join('', [
      if std.codepoint(c) >= 65 && std.codepoint(c) <= 90 then
        (if i > 0 then '-' else '') + std.asciiLower(c)
      else
        c
      for i in std.range(0, std.length(chars) - 1)
      for c in [chars[i]]
    ]),

  normalizeName(name):: std.strReplace(std.strReplace(name, '.', '-'), '_', '-'),

  withoutSchema(object):: std.prune(std.mergePatch(object, { '$schema': null })),
}
