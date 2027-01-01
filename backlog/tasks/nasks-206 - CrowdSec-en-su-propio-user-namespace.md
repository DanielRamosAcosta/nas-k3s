---
id: NASKS-206
title: CrowdSec en su propio user namespace
status: Done
assignee: []
created_date: '2027-01-01T14:41:38Z'
updated_date: '2027-01-01T15:00:36Z'
field_updated_at:
  status: '2027-01-01T15:00:36.495Z'
  content: '2027-01-01T14:59:53.029Z'
labels:
  - security
  - crowdsec
dependencies: []
references:
  - https://github.com/DanielRamosAcosta/nas-k3s/pull/657
  - https://kubernetes.io/docs/concepts/workloads/pods/user-namespaces/
priority: low
ordinal: 95000
workflow_history:
  - at: '2027-01-01T14:41:38Z'
    status: To Do
  - at: '2027-01-01T14:41:38Z'
    from: To Do
    status: In Progress
  - at: '2027-01-01T14:58:55Z'
    checked: {ac: [1, 2, 3], dod: [1]}
  - at: '2027-01-01T15:00:36Z'
    from: In Progress
    status: Done
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Ejecutar los pods de CrowdSec en su propio user namespace (`hostUsers: false`), para que su root no tenga privilegios en el NAS.

## 🎯 Contexto funcional

El LAPI y el agente de CrowdSec corren como root porque ni la imagen ni el chart soportan otra cosa. Con un user namespace, si alguien escapa del contenedor se encuentra en el host con un uid sin privilegios.

## ⚙️ Contexto técnico

- El chart lo permite con `lapi.podSpec.hostUsers` y `agent.podSpec.hostUsers`. Su aviso sobre los logs del host no aplica: el agente lee de Loki.
- El NAS lo soporta: kernel 6.18, containerd 2.2 (el runtime anuncia `userNamespaces`), K3s 1.35 y btrfs. Los pods solo montan ConfigMaps, Secrets y `emptyDir`.
- Sin usuario `kubelet`, los uids de los pods salen de 65536 en adelante. Ese rango se solapa con los subuids de los usuarios del NAS, que hoy nadie usa. Si algún día se usa Podman o Docker rootless, habrá que darle un rango propio a `kubelet` en el repo `system`.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 El root del LAPI y del agente es un uid sin privilegios en el NAS
- [x] #2 El LAPI vuelve a arrancar al recrear su sandbox con el mismo emptyDir
- [x] #3 El bouncer de Traefik consulta al LAPI y el agente lee los logs de Loki
<!-- AC:END -->

## Definition of Done
<!-- DOD:BEGIN -->
- [x] #1 desplegar con /deploy
<!-- DOD:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. hostUsers = false en los valores del LAPI y del agente.
2. Desplegar y comprobar uid_map, el bouncer, Loki y la recreación del sandbox.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Desplegado en la PR #660. El root del LAPI y del agente es un uid por encima de 1.000 millones en el NAS, y el LAPI vuelve a arrancar al recrear su sandbox.

Corrección: los uids no salen de 65536 en adelante, como dicen la descripción y el commit. Kubernetes elige los bloques de un espacio mucho mayor (en la prueba, 2324365312 y 1130299392), así que coincidir con los subuids de los usuarios del NAS es posible, pero muy improbable.
<!-- SECTION:NOTES:END -->
