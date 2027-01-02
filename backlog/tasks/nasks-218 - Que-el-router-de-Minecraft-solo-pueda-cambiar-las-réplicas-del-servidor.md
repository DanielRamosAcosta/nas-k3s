---
id: NASKS-218
title: Que el router de Minecraft solo pueda cambiar las réplicas del servidor
status: In Progress
assignee: []
created_date: '2027-01-02T12:52:49Z'
updated_date: '2027-01-02T12:52:50Z'
field_updated_at:
  status: '2027-01-02T12:52:50.141Z'
  content: '2027-01-02T12:52:50.141Z'
labels:
  - security
  - minecraft
dependencies: []
references:
  - https://github.com/itzg/mc-router/blob/v1.58.10/server/k8s.go
priority: high
ordinal: 107000
workflow_history:
  - at: '2027-01-02T12:52:49Z'
    status: To Do
  - at: '2027-01-02T12:52:50Z'
    from: To Do
    status: In Progress
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

El router de Minecraft puede modificar entero el StatefulSet `minecraft`, cuando solo necesita cambiar sus réplicas. Quien lo comprometa podría convertirlo en un pod con acceso de root al NAS.

## 🎯 Contexto funcional

El router acepta conexiones de fuera del clúster, despierta el servidor cuando alguien se conecta y lo duerme tras una hora sin jugadores. Para eso basta con cambiar el número de réplicas.

## ⚙️ Contexto técnico

- Comprobado con `kubectl patch --dry-run=server` y la identidad del router: el API server acepta un pod `privileged`, con `hostPID` y `/` del host montado. El user namespace propio no lo evita, porque el mismo parche lo quita.
- mc-router 1.58.10 (`server/k8s.go`) intenta un `patch` del StatefulSet y, si se le prohíbe, usa `UpdateScale` sobre `statefulsets/scale`. Solo le hace falta `get` y `update` ahí.
- Descartado: Pod Security Admission. `baseline` prohíbe todo `hostPath`, que usan 37 de los 73 pods.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 El router solo puede cambiar las réplicas de minecraft, y la simulación del ataque se rechaza
- [ ] #2 El servidor sigue despertándose al conectarse y durmiéndose tras una hora sin jugadores
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Quitar la escritura sobre `statefulsets` y dejar `get` y `update` en `statefulsets/scale`.
2. Pasar /simplify a este cambio y a los de NASKS-216 y NASKS-217.
3. Desplegar, repetir la simulación del ataque y probar que el servidor se despierta y se duerme.
<!-- SECTION:PLAN:END -->
