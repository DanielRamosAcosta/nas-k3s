---
id: NASKS-135
title: Defaults F08 - Zona horaria de la conexión de grimmory
status: Done
assignee: []
created_date: 2026-12-08 14:30
labels:
  - grimmory
  - bug
dependencies:
  - NASKS-134
references:
  - doc-8
parent_task_id: NASKS-127
priority: low
ordinal: 8
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Sustituir `DATABASE_URL` por `DATABASE_HOST` + `DATABASE_NAME` en grimmory.

## 🎯 Contexto funcional

Problema real 6: nuestro `DATABASE_URL` pierde `connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true` de upstream.

## ⚙️ Contexto técnico

- `lib/media/grimmory/grimmory.libsonnet`. Comparar timestamps (subidas, progreso de lectura) antes/después.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 grimmory conecta con `DATABASE_HOST`/`DATABASE_NAME`
- [x] #2 Timestamps correctos antes y después del cambio
- [x] #3 Pods afectados Ready y sin errores nuevos en Loki tras cada despliegue
- [x] #4 Hallazgos marcados como aplicados/descartados en el informe de auditoría
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Cambiar `DATABASE_URL` por `DATABASE_HOST` + `DATABASE_NAME` (el puerto 3306 y el usuario ya cuadran con `application.yaml@v3.5.1`).
2. Comprobar que `grimmory` tiene permiso para el `createDatabaseIfNotExist=true` que vuelve con la URL de upstream.
3. Comparar timestamps en la BD antes y después.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
- PR #423 (`2077c0e`).
- La URL de upstream vuelve a llevar `createDatabaseIfNotExist=true&connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true`. El usuario `grimmory` tiene `ALL` sobre `grimmory.*`, así que el `CREATE DATABASE IF NOT EXISTS` no falla.
- Arranque: Hikari `Added connection`, `Started BookloreApplication`, sin errores en Loki; `books.danielramos.me` y `/api/v1/healthcheck` → 200; App Synced/Healthy.
- Timestamps (consulta directa a MariaDB, antes → después): `max(book.added_on)` 2026-10-18 13:09:48, `max(tasks.created_at)` 2026-12-08 01:30:00, `max(audit_log.created_at)` 2026-12-08 01:30:00, sin cambios. MariaDB (`SYSTEM` = `WET`) y el pod (`TZ=Atlantic/Canary`) coinciden con UTC en invierno, así que hoy no puede verse un desfase; el cambio evita la hora de diferencia en verano. No se pudo comparar en la UI: la prueba en el navegador volvió a la pantalla de login de grimmory (no había sesión de Authelia).
<!-- SECTION:NOTES:END -->
