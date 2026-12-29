---
id: NASKS-157
title: Recrear los Jobs de un solo uso de las bases de datos al cambiar
status: Done
assignee: []
created_date: 2026-12-13 19:00
labels:
  - databases
  - argocd
dependencies: []
priority: low
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Dar a los Jobs de un solo uso de Postgres y MariaDB la misma anotación `Replace=true,Force=true` que ya tenía el de CouchDB, y de paso dos retoques en CouchDB: el formato de `cors.origins` y el nombre del contenedor de su Job.

## 🎯 Contexto funcional

- Cuando Renovate sube la imagen de Postgres o MariaDB, el sync de sus Jobs `create-user-*` y `create-monitoring-user` falla con "field is immutable" y la Application se queda OutOfSync.

## ⚙️ Contexto técnico

- La anotación pasa a un helper común (`u.argocd.recreateOnChange`) con la explicación, en lugar de repetirla en cada Job.
- Los scripts son idempotentes (`IF NOT EXISTS`, `CREATE ... IF NOT EXISTS`, `GRANT`), así que recrearlos es seguro. Los CronJobs no la llevan.
- CouchDB: `cors.origins` separado con `, ` como `headers` y `methods`; el contenedor del Job pasa a `create-user-<name>`, como en Postgres y MariaDB.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Los Jobs `create-user-*` y `create-monitoring-user` de Postgres y MariaDB llevan la anotación; los CronJobs no
- [x] #2 El contenedor del Job de CouchDB se llama `create-user-<name>`
- [x] #3 CouchDB sigue aceptando CORS de los tres orígenes
- [x] #4 Todos los Jobs recreados terminan bien
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
PR #479 (`8e20d06`).

- La anotación vive en `u.argocd.recreateOnChange` (`lib/utils/argocd.libsonnet`), con la explicación que antes estaba solo en CouchDB. La llevan los 15 Jobs de un solo uso: 11 `postgres-create-user-*`, `postgres-create-monitoring-user`, `mariadb-create-user-grimmory`, `mariadb-create-monitoring-user` y `couchdb-create-user-obsidian`. Los tres CronJobs de Postgres no la llevan.
- Antes de aplicarla se revisaron los scripts de Postgres y MariaDB: todos usan `IF NOT EXISTS` o equivalentes, así que se pueden recrear.
- Al sincronizar, Argo CD recreó los 15 Jobs a la vez (la anotación nueva los dejaba OutOfSync) y todos terminaron bien. postgres, mariadb y couchdb están `Synced`/`Healthy`.
- CouchDB cargó el `cors.origins` con `, `: un preflight `OPTIONS` devuelve `Access-Control-Allow-Origin` para los tres orígenes y nada para uno ajeno.
<!-- SECTION:NOTES:END -->
