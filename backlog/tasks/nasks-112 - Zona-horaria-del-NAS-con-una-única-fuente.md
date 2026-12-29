---
id: NASKS-112
title: Zona horaria del NAS con una única fuente
status: Done
assignee: []
created_date: 2026-11-29 21:20
labels:
  - kotlin-migration-review
  - naming
dependencies: []
priority: low
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

La zona horaria del NAS (`Atlantic/Canary`) pasa a tener una única fuente: la constante `u.timezone` y el helper `u.envVars.tz()` en `lib/utils/envVars.libsonnet`. `TZ` va como variable con valor directo y la última de `env` en los 17 contenedores que la usaban, fuera de los ConfigMaps `*-config-env`. seerr y wger pasan de `Europe/Madrid` a `Atlantic/Canary`, incluido el `TIME_ZONE` de Django.

## 🎯 Contexto funcional

Alineación para la migración a cdk8s, y corrección de seerr y wger, que usaban la hora peninsular (una hora más).

## ⚙️ Contexto técnico

- No se tocan el `zoneinfo` por usuario de `users_database.yml` (Authelia) ni `FS_TIMEZONE` de facturascripts.
- wger, revisado antes de desplegar:
  - `USE_TZ = True`: Django guarda en UTC y `TIME_ZONE` solo afecta a cómo se muestra e interpreta la hora local.
  - Celery hereda la zona (`enable_utc=True`).
  - celery-beat solo programa tareas de mantenimiento (flush de sesiones y tokens JWT/OIDC, reconciliar categorías de medidas, sync semanal de ejercicios) a horas aleatorias elegidas al arrancar.
- `wger-provision-oidc` es un hook `PostSync` con `BeforeHookCreation`: ArgoCD lo recrea y no choca con la inmutabilidad del Job.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Constante y helper en `utils`; `TZ` es la última variable de `env`, con valor directo, en los 17 contenedores, y ya no está en ningún ConfigMap
- [x] #2 seerr y wger (incluido `TIME_ZONE`) usan `Atlantic/Canary`
- [x] #3 Los pods arrancan y la hora local dentro de los contenedores es la de Canarias
<!-- AC:END -->
