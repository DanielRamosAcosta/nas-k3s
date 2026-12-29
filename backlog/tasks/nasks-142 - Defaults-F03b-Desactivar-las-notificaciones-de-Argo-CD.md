---
id: NASKS-142
title: Defaults F03b - Desactivar las notificaciones de Argo CD
status: Done
assignee: []
created_date: 2026-12-08 15:30
labels:
  - argocd
  - defaults
dependencies:
  - NASKS-130
references:
  - doc-8
parent_task_id: NASKS-127
priority: low
ordinal: 3.5
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Desactivar el controlador de notificaciones de Argo CD (`notifications.enabled: false`), que no se usa.

## 🎯 Contexto funcional

Decisión del usuario: las notificaciones no se usan (no hay triggers, templates, servicios ni suscripciones). El controlador consume recursos y mantiene un ConfigMap/Secret sin uso.

## ⚙️ Contexto técnico

- `lib/system/argocd/argocd.libsonnet`: `notifications: { enabled: false }` en los values del chart.
- Diff esperado: desaparecen el Deployment `argocd-notifications-controller` y sus recursos (ConfigMap, Secret, ServiceAccount, RBAC); nada más.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 `notifications.enabled: false` desplegado y la app `argocd` Synced/Healthy
- [x] #2 El render solo elimina los recursos del controlador de notificaciones
- [x] #3 ArgoCD poda esos recursos del clúster y el resto de pods de argocd siguen sanos
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Añadir `notifications: { enabled: false }` en `lib/system/argocd/argocd.libsonnet`.
2. Comprobar con `tk export` antes/después que solo desaparecen los recursos de notificaciones.
3. Desplegar dentro del lote 1 (PR #418) y verificar la poda.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
- PR #418 → `b0bdaa1` (commit de rama `chore(argocd): disable the unused notifications controller`).
- Diff de render: solo desaparecen `Deployment`, `ConfigMap argocd-notifications-cm`, `Secret argocd-notifications-secret`, `ServiceAccount`, `Role`/`RoleBinding` y `ClusterRole`/`ClusterRoleBinding` de `argocd-notifications-controller`. El chart no renderizaba Service de métricas (métricas desactivadas), así que no había uno que borrar.
- Pruebas: los 4 recursos consultados (`cm`, `secret`, `sa`, `deploy`) dan `NotFound`; quedan `argocd-server`, `argocd-repo-server`, `argocd-applicationset-controller` (y el application-controller) sanos; todas las Applications `Synced/Healthy`.
<!-- SECTION:NOTES:END -->
