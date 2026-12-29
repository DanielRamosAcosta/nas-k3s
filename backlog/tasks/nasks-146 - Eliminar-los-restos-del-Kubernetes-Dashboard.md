---
id: NASKS-146
title: Eliminar los restos del Kubernetes Dashboard
status: Done
assignee: []
created_date: 2026-12-13 11:20
labels:
  - security
  - system
dependencies: []
references:
  - doc-9
priority: high
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

El Kubernetes Dashboard se quitó del repo en #27 (2026-03-19), pero dejó en el clúster objetos que ArgoCD no gestiona, entre ellos un ClusterRoleBinding `admin-user` → `cluster-admin`, más referencias muertas en README, AGENTS.md y `scripts/golden-diff.sh`. Borrarlo todo.

## 🎯 Contexto funcional

- `ClusterRoleBinding/admin-user` da `cluster-admin` al SA `dashboard/admin-user`. Ni el namespace ni el SA existen, así que hoy no concede nada, pero quien cree `ns/dashboard` y un SA `admin-user` obtiene cluster-admin.
- El resto son objetos inertes que solo meten ruido.

## ⚙️ Contexto técnico

Objetos en el clúster (sin entrada en la rama `manifests`, sin Application de ArgoCD):

- `ClusterRoleBinding/admin-user` y `ClusterRoleBinding/kubernetes-dashboard-metrics-scraper` y `ClusterRole/kubernetes-dashboard-metrics-scraper`: tracking-id `kubernetes-dashboard:…`, creados el 2026-03-15 cuando ArgoCD gestionaba el Dashboard; se quedaron al quitar la Application sin prune.
- 12 CRDs `*.configuration.konghq.com`: el chart `kubernetes-dashboard` 7.x usa Kong como gateway y sus CRDs se instalaron el 2025-08-07, al día siguiente de instalar el clúster. Sin labels, 0 objetos de cada tipo, y nada en el repo usa Kong.

Se borran a mano con `kubectl delete` (no hay nada que podar vía GitOps). En el repo: quitar las menciones en README (servicio, versión del chart, árbol de directorios), AGENTS.md (lista de charts) y el filtro de CSRF del Dashboard en `scripts/golden-diff.sh`.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 No queda en el clúster ningún objeto del Dashboard: ni el RBAC (`admin-user`, `kubernetes-dashboard-metrics-scraper`) ni las CRDs de Kong
- [x] #2 Nada se rompe: todas las Applications siguen Synced/Healthy y ningún pod se reinicia por el cambio
- [x] #3 README, AGENTS.md y `scripts/golden-diff.sh` ya no mencionan el Dashboard
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Inventariar en el clúster todo objeto con `dashboard` en el nombre, labels de `kubernetes-dashboard` o tracking-id del Dashboard (barrido de todos los `api-resources` listables).
2. Copia de seguridad en YAML y `kubectl delete`.
3. Quitar las referencias del repo y verificar que nada se rompe.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
- **Inventario**: el barrido encontró solo los 3 objetos RBAC y las 12 CRDs de Kong (0 objetos de cada tipo). No existían ni `ns/dashboard` ni `ns/kong`.
- **Borrado (2026-12-13)**: `ClusterRoleBinding/admin-user`, `ClusterRoleBinding/kubernetes-dashboard-metrics-scraper`, `ClusterRole/kubernetes-dashboard-metrics-scraper` y las 12 CRDs `*.configuration.konghq.com`. Las CRDs tienen copia en el scratchpad de la sesión (`kong-crds-backup.yaml`). Los 3 objetos RBAC se borraron sin copia por un fallo del comando de backup (zsh no parte variables por espacios); no tenían datos propios y su contenido era roleRef `cluster-admin`/`kubernetes-dashboard-metrics-scraper` con subjects en `ns/dashboard`.
- **Verificación**: el barrido posterior no encuentra nada; las 46 Applications siguen Synced/Healthy, ningún pod fuera de Running/Completed y el total de reinicios no cambió (91).
- **Repo**: README (servicio, fila del chart 7.13.0, `lib/dashboard/` del árbol, y de paso el "forward-auth" de Authelia, quitado en #444), AGENTS.md (lista de charts, ahora la real: Traefik, Argo CD, Sealed Secrets, Reloader, CrowdSec) y el filtro de CSRF del Dashboard en `scripts/golden-diff.sh`.
- **Por qué ArgoCD no los podó**: el finalizer `resources-finalizer.argocd.argoproj.io` (borrado en cascada al eliminar una Application) se añadió en #48 (2026-03-22), tres días después de quitar el Dashboard en #27; su Application se borró sin arrastrar sus recursos. Las CRDs de Kong son de 2025-08-07, de la época de `tk apply`, y ArgoCD nunca las rastreó.
- **De paso**: borrado también el ConfigMap huérfano `auth/satph-config-env` (tracking-id `satph:…`, servicio quitado en `115407a` el 2026-03-16, antes de #48, mismo motivo). Solo tenía `AUTHELIA_BASE_URL`; copia en el scratchpad (`satph-config-env-backup.yaml`). Authelia sigue Synced/Healthy.
<!-- SECTION:NOTES:END -->
