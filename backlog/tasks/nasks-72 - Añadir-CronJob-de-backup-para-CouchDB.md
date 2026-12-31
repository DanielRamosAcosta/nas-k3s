---
id: NASKS-72
title: Añadir CronJob de backup para CouchDB
status: In Progress
assignee: []
created_date: '2026-06-25T22:53:00Z'
updated_date: '2026-12-31T16:12:51Z'
field_updated_at:
  status: '2026-12-31T16:11:20.838Z'
  content: '2026-12-31T16:12:51.604Z'
labels: []
dependencies:
  - NASKS-71
references:
  - lib/databases/postgres
  - lib/databases/couchdb
priority: high
ordinal: 68000
workflow_history:
  - at: '2026-12-31T16:11:20Z'
    from: To Do
    status: In Progress
  - at: '2026-12-31T16:12:51Z'
    checked: {ac: [2, 3]}
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Añadir un CronJob que haga un dump periódico de la(s) database(s) de CouchDB a `/cold-data`, como red de seguridad más allá de las réplicas de los dispositivos LiveSync.

## 🎯 Contexto funcional

CouchDB (desplegado en NASKS-71 (Desplegar CouchDB para Obsidian LiveSync)) sirve como backend de Obsidian LiveSync, que replica la base de datos en cada dispositivo, así que existe una recuperación natural ("rebuild from this device"). Por eso el despliegue inicial se hizo **sin backup dedicado**.

Sin embargo, un backup dedicado protege de dos escenarios:
1. Una **corrupción que se propague a todos los dispositivos** antes de detectarla.
2. Que en el futuro se alojen en este CouchDB **otras apps cuyos datos NO estén replicados** en dispositivos — ahí el backup deja de ser opcional.

## ⚙️ Contexto técnico

- Replicar el patrón de backup ya existente en Postgres (`backup.sh` + `cleanup.sh`): un CronJob que vuelca periódicamente las databases de CouchDB a `/cold-data` (HDD), con rotación/limpieza de backups antiguos.
- Vivirá en el módulo `lib/databases/couchdb/`.
- El dump de CouchDB puede hacerse vía la API HTTP (p. ej. `couchbackup`/`couchdb-dump` o un simple `curl` a `_all_docs?include_docs=true` / replicación a fichero), autenticándose con las credenciales admin desde el SealedSecret (scope strict, namespace `databases`).
- Prioridad baja: no bloquea el despliegue; las réplicas de los dispositivos cubren el caso común.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 CronJob de backup en el módulo lib/databases/couchdb/ que vuelca la(s) database(s) de CouchDB a /cold-data de forma periódica
- [x] #2 Limpieza/rotación de backups antiguos (estilo cleanup.sh de Postgres)
- [x] #3 Backup verificado: un dump se puede restaurar correctamente en una database de CouchDB
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. `backup.sh` común: con `DATA_DIR` guarda ese directorio en vez de los volcados.
2. `DirectoryBackup` en `Backups.kt` y CronJob `couchdb-backup` a la 01:00: restic lee `/data/couchdb` en solo lectura, en caliente, como recomienda la documentación de CouchDB (los `.couch` solo crecen por el final).
3. Ensayo en un pod temporal: copia, restauración en un CouchDB de usar y tirar y comparación de recuentos.
4. Crear `/cold-data/couchdb/restic` (uid 40043), desplegar, lanzar la primera copia y escribir la guía.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Implementado en local el 31-12-2026, sin desplegar. El CronJob `couchdb-backup` copia los ficheros de CouchDB con restic en vez de volcarlos por la API: es lo que describe la documentación oficial.

Ensayo en un pod temporal: 1 GB copiado en 3 s (861 MB en restic) y restaurado en un CouchDB de usar y tirar, con documentos, revisiones, contenido y permisos idénticos a los reales en las cuatro bases. `/cold-data/couchdb/restic` ya está creado en el NAS (uid 40043).

Pendiente: desplegar y lanzar la primera copia real.
<!-- SECTION:NOTES:END -->
