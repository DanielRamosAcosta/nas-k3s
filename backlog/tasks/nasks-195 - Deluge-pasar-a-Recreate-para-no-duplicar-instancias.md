---
id: NASKS-195
title: Deluge - pasar a Recreate para no duplicar instancias
status: Done
assignee: []
created_date: 2026-12-24 13:06
labels:
  - arr
  - bug
dependencies: []
references:
  - https://github.com/DanielRamosAcosta/nas-k3s/pull/573
priority: medium
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

En cada actualización de Deluge conviven unos segundos dos instancias sobre el mismo `/config`. Con `Recreate` se apaga la vieja antes de arrancar la nueva.

## 🎯 Contexto funcional

Dos instancias a la vez pueden pisarse la lista de torrents. Pasó el 22-12-2026 al cambiar la imagen, sin daños visibles. A cambio, Deluge se queda parado un momento en cada despliegue.

## ⚙️ Contexto técnico

`strategy = DeploymentStrategy.RECREATE` en `Deluge.kt`. Deshace para Deluge lo que se hizo en NASKS-49 (Migrar StatefulSets a Deployments para zero-downtime rolling updates).

Argo CD puede rechazar el cambio (`spec.strategy.rollingUpdate: Forbidden`); entonces hace falta un patch puntual al Deployment.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 El Deployment `deluge` usa `Recreate` en el clúster y Argo CD está sincronizado
- [x] #2 Al cambiar de pod, el viejo termina antes de que arranque el nuevo
- [x] #3 Los torrents siguen cargados y sin errores
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
- Desplegado el 24-12-2026 en la PR #576. Argo CD rechazó el cambio y se aplicó el patch puntual al Deployment; después sincronizó solo.
- El pod no se reinició con el cambio, así que el relevo sin solape (#2) no se ha visto en la práctica. Se da por bueno por decisión de Daniel, porque es el comportamiento documentado de `Recreate`.
- Las demás apps con el mismo problema se cambiaron en NASKS-196 (Pasar a Recreate las apps que no admiten dos instancias).
<!-- SECTION:NOTES:END -->
