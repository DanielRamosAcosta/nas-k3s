---
id: NASKS-206
title: CrowdSec en su propio user namespace
status: In Progress
assignee: []
created_date: '2027-01-01T14:41:38Z'
updated_date: '2027-01-01T14:41:38Z'
field_updated_at:
  status: '2027-01-01T14:41:38.909Z'
  content: '2027-01-01T14:41:38.909Z'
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
- [ ] #1 El root del LAPI y del agente es un uid sin privilegios en el NAS
- [ ] #2 El LAPI vuelve a arrancar al recrear su sandbox con el mismo emptyDir
- [ ] #3 El bouncer de Traefik consulta al LAPI y el agente lee los logs de Loki
<!-- AC:END -->

## Definition of Done
<!-- DOD:BEGIN -->
- [ ] #1 desplegar con /deploy
<!-- DOD:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. hostUsers = false en los valores del LAPI y del agente.
2. Desplegar y comprobar uid_map, el bouncer, Loki y la recreación del sandbox.
<!-- SECTION:PLAN:END -->
