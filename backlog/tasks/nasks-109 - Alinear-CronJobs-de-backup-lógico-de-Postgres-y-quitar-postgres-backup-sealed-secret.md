---
id: NASKS-109
title: Alinear CronJobs de backup lógico de Postgres y quitar postgres-backup-sealed-secret
status: Done
assignee: []
created_date: 2026-11-29 19:30
labels:
  - kotlin-migration-review
  - postgres
  - naming
dependencies: []
priority: medium
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Renombrar los scripts y contenedores de `postgres-logical-dump` y `postgres-logical-prune` según la convención que deriva cdk8s, y quitar `postgres-backup-sealed-secret`, que solo existía para renombrar `POSTGRES_PASSWORD` a `PGPASSWORD`.

## 🎯 Contexto funcional

En la migración a cdk8s (Kotlin) los CronJobs de backup de Postgres se derivan por convención: el script se llama `<app>.<propósito>.sh` (ConfigMap `<app>-<propósito>-sh`) y el contenedor se llama como el propósito del CronJob. `postgres-restore` ya cumple; dump y prune no. Ninguno de estos cambios altera el comportamiento.

## ⚙️ Contexto técnico

- `postgres.dump.sh` → `postgres.logical-dump.sh` (ConfigMap `postgres-logical-dump-sh`, contenedor `logical-dump`).
- `postgres.dump-prune.sh` → `postgres.logical-prune.sh` (ConfigMap `postgres-logical-prune-sh`, contenedor `logical-prune`).
- `PGPASSWORD` de `postgres-logical-dump` y `postgres-restore` pasa a leerse directamente de `postgres-sealed-secret`/`POSTGRES_PASSWORD`, con un helper nuevo en `lib/utils/envVars.libsonnet` (variable con un nombre distinto al de la clave). Se elimina `backupSecrets`.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Scripts, ConfigMaps y contenedores de dump y prune siguen la convención, sin referencias a los nombres viejos fuera de tareas cerradas
- [x] #2 `PGPASSWORD` se lee de `postgres-sealed-secret`/`POSTGRES_PASSWORD` mediante un helper de `utils`; `postgres-backup-sealed-secret` desaparece del código y del clúster
- [x] #3 ArgoCD hace prune de `ConfigMap/postgres-dump-sh`, `ConfigMap/postgres-dump-prune-sh`, `SealedSecret/postgres-backup-sealed-secret` y de su `Secret`
- [x] #4 Un dump y un prune lanzados a mano terminan OK, sin errores de autenticación y con `backup_log` actualizado; los Jobs de prueba se borran después
- [x] #5 El CronJob `postgres-restore` en `manifests` referencia `postgres-sealed-secret`/`POSTGRES_PASSWORD`, con `PGPASSWORD` antes de `POD_NAME`
<!-- AC:END -->
