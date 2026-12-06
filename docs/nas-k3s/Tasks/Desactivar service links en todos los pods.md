---
title: "Desactivar service links en todos los pods"
status: In Progress
priority: 3
labels: [kubernetes, refactor]
parent:
references: []
created_date: 2026-12-06 12:00
---

## Description

## 📌 TLDR

Poner `enableServiceLinks: false` en todos los pods (una vez, en `utils`) para que Kubernetes deje de inyectar las variables `<SVC>_SERVICE_HOST`/`<SVC>_PORT…` de cada Service del namespace.

## 🎯 Contexto funcional

Los service links son una herencia de los links de Docker. Nadie los usa (comprobado con grep en `lib/` y en la rama `manifests`), contaminan la configuración de las apps que leen variables con su propio prefijo (Immich e Invidious ya lo desactivaban por eso) y llenan el entorno de ruido. `KUBERNETES_SERVICE_HOST`/`PORT` se siguen inyectando igual.

## ⚙️ Contexto técnico

- `labelApp` (`lib/utils/core.libsonnet`) ya estampa la anotación de Reloader; ahí se añade `enableServiceLinks: false` al pod template de Deployments, StatefulSets, DaemonSets, Jobs y CronJobs.
- Se quitan los `withEnableServiceLinks(false)` explícitos que pasan a ser redundantes.
- Charts de Helm (Traefik, CrowdSec, sealed-secrets, reloader, argo-cd): solo vía values si el chart lo admite.

## Acceptance Criteria

- [ ] #1 Todos los pods generados por nosotros (Deployment/StatefulSet/DaemonSet/Job/CronJob) llevan `enableServiceLinks: false`, definido una sola vez en `utils`
- [ ] #2 Sin `withEnableServiceLinks(false)` explícitos por app
- [ ] #3 Charts de Helm: activado vía values donde el chart lo admite; documentados los que no
- [ ] #4 Tras el despliegue todos los pods arrancan y no hay errores nuevos de configuración/conexión en Loki

## Implementation Plan

1. `labelApp` añade `enableServiceLinks: false` al pod template de Deployment/StatefulSet/DaemonSet/Job (`spec.template.spec`) y CronJob (`spec.jobTemplate.spec.template.spec`), saltándose los recursos renderizados por Helm (`app.kubernetes.io/managed-by: Helmraiser`).
2. Quitar los `withEnableServiceLinks(false)` explícitos (authelia, wger ×4, mautrix-whatsapp, synapse, immich-ml, invidious ×2).
3. Charts: ninguno de los vendorizados (traefik, crowdsec, sealed-secrets, reloader, argo-cd) expone `enableServiceLinks` en sus templates → se quedan como están.
4. Diff de `tk export` antes/después: solo cambia la línea `enableServiceLinks: false` en 66 workloads.

## Implementation Notes
