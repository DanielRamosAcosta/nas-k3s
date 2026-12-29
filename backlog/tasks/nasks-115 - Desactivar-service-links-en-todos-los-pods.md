---
id: NASKS-115
title: Desactivar service links en todos los pods
status: Done
assignee: []
created_date: 2026-12-06 12:00
labels:
  - kubernetes
  - refactor
dependencies: []
priority: low
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Poner `enableServiceLinks: false` en todos los pods (una vez, en `utils`) para que Kubernetes deje de inyectar las variables `<SVC>_SERVICE_HOST`/`<SVC>_PORT…` de cada Service del namespace.

## 🎯 Contexto funcional

Los service links son una herencia de los links de Docker. Nadie los usa (comprobado con grep en `lib/` y en la rama `manifests`), contaminan la configuración de las apps que leen variables con su propio prefijo (Immich e Invidious ya lo desactivaban por eso) y llenan el entorno de ruido. `KUBERNETES_SERVICE_HOST`/`PORT` se siguen inyectando igual.

## ⚙️ Contexto técnico

- `labelApp` (`lib/utils/core.libsonnet`) ya estampa la anotación de Reloader; ahí se añade `enableServiceLinks: false` al pod template de Deployments, StatefulSets, DaemonSets, Jobs y CronJobs.
- Se quitan los `withEnableServiceLinks(false)` explícitos que pasan a ser redundantes.
- Charts de Helm (Traefik, CrowdSec, sealed-secrets, reloader, argo-cd): solo vía values si el chart lo admite.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Todos los pods generados por nosotros (Deployment/StatefulSet/DaemonSet/Job/CronJob) llevan `enableServiceLinks: false`, definido una sola vez en `utils`
- [x] #2 Sin `withEnableServiceLinks(false)` explícitos por app
- [x] #3 Charts de Helm: activado vía values donde el chart lo admite; documentados los que no
- [x] #4 Tras el despliegue todos los pods arrancan y no hay errores nuevos de configuración/conexión en Loki
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. `labelApp` añade `enableServiceLinks: false` al pod template de Deployment/StatefulSet/DaemonSet/Job (`spec.template.spec`) y CronJob (`spec.jobTemplate.spec.template.spec`), saltándose los recursos renderizados por Helm (`app.kubernetes.io/managed-by: Helmraiser`).
2. Quitar los `withEnableServiceLinks(false)` explícitos (authelia, wger ×4, mautrix-whatsapp, synapse, immich-ml, invidious ×2).
3. Charts: ninguno de los vendorizados (traefik, crowdsec, sealed-secrets, reloader, argo-cd) expone `enableServiceLinks` en sus templates → se quedan como están.
4. Diff de `tk export` antes/después: solo cambia la línea `enableServiceLinks: false` en 66 workloads.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
- Desplegado en #396 (`8da7c94`). 56 pods corren con `enableServiceLinks: false`; los que no lo llevan son los de los charts de Helm, los de sistema de k3s (coredns, metrics-server, local-path, svclb) y pods de Jobs/CronJobs creados antes del cambio.
- Charts sin soporte en values (se quedan con service links): traefik, crowdsec, sealed-secrets, reloader, argo-cd.
- Gotcha: los Jobs `postgres-create-user-*`, `postgres-create-monitoring-user`, `mariadb-create-user-grimmory` y `mariadb-create-monitoring-user` no llevan `Replace=true,Force=true` (couchdb sí) → al cambiar su pod template (inmutable) ArgoCD no pudo aplicarlos y `postgres`/`mariadb` se quedaron OutOfSync. Se borraron a mano los Jobs completados (scripts idempotentes) y ArgoCD los recreó. Volverá a pasar con cualquier cambio en su template.
- Loki: solo errores de conexión transitorios mientras postgres/valkey/couchdb reiniciaban (21:28–21:29 UTC); a partir de las 21:31 nada nuevo, ninguna app echa en falta variables `*_SERVICE_*`/`*_PORT`.
<!-- SECTION:NOTES:END -->
