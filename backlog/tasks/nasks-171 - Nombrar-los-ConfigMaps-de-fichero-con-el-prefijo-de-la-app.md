---
id: NASKS-171
title: Nombrar los ConfigMaps de fichero con el prefijo de la app
status: Done
assignee: []
created_date: 2026-12-14 22:45
labels:
  - refactor
dependencies: []
priority: low
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Un ConfigMap de fichero se llama `<app>-<fichero normalizado>`: `u.configMap.forFile(app, fileName, content)`. Las claves y ficheros que ya llevaban el prefijo de la app lo pierden (`postgres.create-user.sh` → `create-user.sh`).

## 🎯 Contexto funcional

Evita colisiones latentes en namespaces compartidos (`config-yaml` existía en beets y en matrix). Sin cambio de comportamiento; Reloader reinicia los workloads afectados una vez.

## ⚙️ Contexto técnico

- `<app>` es la app de ArgoCD (etiqueta `app`): Synapse y mautrix → `matrix-…`, squaremap → `minecraft-…`, el exporter de Postgres → `postgres-…`.
- `forEnv` no cambia. Los montajes usan la clave del `data`, no el nombre del ConfigMap.
- Se conservan las claves que son el nombre que espera la propia app (`slskd.yml`, `immich.json`, `sftpgo.json`, `configuration.yml`…).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 `forFile` recibe la app y todas las llamadas la pasan
- [x] #2 Los scripts de postgres, mariadb y couchdb, `couchdb.config.ini` y `postgres-queries.yml` pierden el prefijo en fichero, clave y ruta
- [x] #3 El contenido de cada ConfigMap es idéntico byte a byte y el diff solo toca nombres, montajes y rutas
- [x] #4 Tras desplegar, los workloads y Jobs afectados arrancan bien
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Cambiar la firma de `forFile`, pasar la app en las 34 llamadas y `git mv` de los ficheros con prefijo, actualizando `importstr`, claves y rutas.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
PR #497 (`f92052f`).

- Además de los scripts y `couchdb.config.ini`, también `postgres-queries.yml` → `queries.yml` (con `PG_EXPORTER_EXTEND_QUERY_PATH`), por la misma regla.
- Los ConfigMaps de BD conservan su nombre (`postgres-create-user-sh`…); solo cambia la clave.
- Verificado en el export: los 43 ConfigMaps de fichero tienen el mismo contenido byte a byte; el resto del diff son nombres de ConfigMap y volumen, `subPath`/`mountPath`, las rutas `/mnt/scripts/…` y la ruta del exporter.
- Actualizadas las menciones en la skill `add-new-ddbb-user` y en el runbook de restore de Postgres.
- En el clúster: ConfigMaps nuevos creados y viejos podados; 22 workloads rotados y sanos; los 15 Jobs de BD terminaron bien con las rutas nuevas; el CORS de CouchDB sigue igual (el `config.ini` renombrado se carga). El agente de CrowdSec reinició mientras Loki rotaba y se recuperó solo.
<!-- SECTION:NOTES:END -->
