---
id: NASKS-130
title: Defaults F03 - URL de Argo CD en notificaciones
status: Done
assignee: []
created_date: 2026-12-08 14:30
labels:
  - argocd
  - bug
dependencies:
  - NASKS-129
references:
  - doc-8
parent_task_id: NASKS-127
priority: low
ordinal: 3
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Fijar `global.domain` en el chart de Argo CD y quitar `configs.cm.url`.

## 🎯 Contexto funcional

Problema real 4: `argocd-notifications-cm` renderiza `argocdUrl: https://argocd.example.com`. Además elimina una opción B.

## ⚙️ Contexto técnico

- `lib/system/argocd/argocd.libsonnet`: `global.domain: argocd.danielramos.me`, quitar `configs.cm.url`.
- Verificado por render: el único otro cambio es el `argocdUrl`. La app `argocd` se sincroniza a sí misma: vigilar la sync.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 `argocdUrl` de notificaciones = `https://argocd.danielramos.me`
- [x] #2 `configs.cm.url` eliminado; login SSO de Argo CD sigue funcionando
- [x] #3 App `argocd` Synced/Healthy tras el despliegue
- [x] #4 Pods afectados Ready y sin errores nuevos en Loki tras cada despliegue
- [x] #5 Hallazgos marcados como aplicados/descartados en el informe de auditoría
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Añadir `global.domain: 'argocd.danielramos.me'` y quitar `configs.cm.url` en `lib/system/argocd/argocd.libsonnet`.
2. Comprobar con `tk export` antes/después que solo cambia `argocdUrl` en `argocd-notifications-cm`.
3. Desplegar (PR + CI + ArgoCD) y verificar ConfigMaps, sync de la app `argocd`, pods, Loki y login SSO.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
- PR #413 → `2143142` (`fix(argocd): set global.domain so notifications use the real Argo CD URL`).
- Diff de render: solo `argocd/ConfigMap-argocd-notifications-cm.yaml` (`argocdUrl: https://argocd.example.com` → `https://argocd.danielramos.me`). Sin cambios de checksums, Ingress, hosts ni args; `argocd-cm` mantiene `url: https://argocd.danielramos.me` derivado de `global.domain`.
- Descartado: derivar el host de la IngressRoute de `global.domain` (fuera de alcance, ganancia nula).
- Pruebas tras el despliegue:
  - `argocd-notifications-cm` `.data.context` = `argocdUrl: https://argocd.danielramos.me`; `argocd-cm` `.data.url` = `https://argocd.danielramos.me` (igual que antes).
  - App `argocd` `Synced/Healthy` en la revisión `deploy: 2143142…`; pods de argocd (server, repo-server, application-controller, notifications, applicationset) `1/1 Running`, sin reinicios nuevos (el cambio de ConfigMap no requiere reinicio).
  - `https://argocd.danielramos.me/` → 200; `/auth/login` → 303 a `https://auth.danielramos.me/api/oidc/authorization` con `redirect_uri=https://argocd.danielramos.me/auth/callback`.
  - Loki `{namespace="argocd"}` desde el despliegue: 0 líneas de error/warn.
<!-- SECTION:NOTES:END -->
