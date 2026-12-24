---
title: "Deluge - pasar a Recreate para no duplicar instancias"
status: In Progress
priority: 2
labels:
  - arr
  - bug
parent:
references:
  - https://github.com/DanielRamosAcosta/nas-k3s/pull/573
created_date: 2026-12-24 13:06
---

## Description

## 📌 TLDR

En cada actualización de Deluge conviven unos segundos dos instancias sobre el mismo `/config`. Con `Recreate` se apaga la vieja antes de arrancar la nueva.

## 🎯 Contexto funcional

Dos instancias a la vez pueden pisarse la lista de torrents. Pasó el 22-12-2026 al cambiar la imagen, sin daños visibles. A cambio, Deluge se queda parado un momento en cada despliegue.

## ⚙️ Contexto técnico

`strategy = DeploymentStrategy.RECREATE` en `Deluge.kt`. Deshace para Deluge lo que se hizo en [[Migrar StatefulSets a Deployments para zero-downtime rolling updates]].

Argo CD puede rechazar el cambio (`spec.strategy.rollingUpdate: Forbidden`); entonces hace falta un patch puntual al Deployment.

## Acceptance Criteria

- [ ] #1 El Deployment `deluge` usa `Recreate` en el clúster y Argo CD está sincronizado
- [ ] #2 Al cambiar de pod, el viejo termina antes de que arranque el nuevo
- [ ] #3 Los torrents siguen cargados y sin errores

## Implementation Plan

## Implementation Notes

