---
title: "Recrear los Jobs de un solo uso de las bases de datos al cambiar"
status: In Progress
priority: 3
labels:
  - databases
  - argocd
parent:
references: []
created_date: 2026-12-13 19:00
---

## Description

## 📌 TLDR

Dar a los Jobs de un solo uso de Postgres y MariaDB la misma anotación `Replace=true,Force=true` que ya tenía el de CouchDB, y de paso dos retoques en CouchDB: el formato de `cors.origins` y el nombre del contenedor de su Job.

## 🎯 Contexto funcional

- Cuando Renovate sube la imagen de Postgres o MariaDB, el sync de sus Jobs `create-user-*` y `create-monitoring-user` falla con "field is immutable" y la Application se queda OutOfSync.

## ⚙️ Contexto técnico

- La anotación pasa a un helper común (`u.argocd.recreateOnChange`) con la explicación, en lugar de repetirla en cada Job.
- Los scripts son idempotentes (`IF NOT EXISTS`, `CREATE ... IF NOT EXISTS`, `GRANT`), así que recrearlos es seguro. Los CronJobs no la llevan.
- CouchDB: `cors.origins` separado con `, ` como `headers` y `methods`; el contenedor del Job pasa a `create-user-<name>`, como en Postgres y MariaDB.

## Acceptance Criteria

- [ ] #1 Los Jobs `create-user-*` y `create-monitoring-user` de Postgres y MariaDB llevan la anotación; los CronJobs no
- [ ] #2 El contenedor del Job de CouchDB se llama `create-user-<name>`
- [ ] #3 CouchDB sigue aceptando CORS de los tres orígenes
- [ ] #4 Todos los Jobs recreados terminan bien

## Implementation Plan

## Implementation Notes
