---
id: NASKS-161
title: Pasar host y LOGICAL_DIR a los scripts de bases de datos desde el jsonnet
status: Done
assignee: []
created_date: 2026-12-13 21:00
labels:
  - databases
  - cleanup
dependencies: []
priority: low
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Que los scripts de bases de datos no traigan escritos a mano valores del despliegue: el host y `LOGICAL_DIR` pasan a ser obligatorios y los pone el jsonnet de cada Job o CronJob. De paso, `${VAR}` en `users_database.yml` de Authelia.

## 🎯 Contexto funcional

- Sin cambio de comportamiento: los Jobs y CronJobs reciben los mismos valores, ahora desde el jsonnet.

## ⚙️ Contexto técnico

- Scripts: `POSTGRES_HOST`, `MYSQL_HOST`, `COUCHDB_HOST`, `PGHOST` y `LOGICAL_DIR` pasan de `${VAR:-default}` a `: "${VAR:?…}"`.
- Jsonnet: el host sale del nombre del Service (los Jobs corren en el mismo namespace) y, en CouchDB, también de su puerto; `LOGICAL_DIR` sale del punto de montaje de los backups.
- Authelia: `${USER_X_PASSWORD}` en `users_database.yml`.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Ningún script trae valores por defecto para el host ni `LOGICAL_DIR`
- [x] #2 Los Jobs de create-user y create-monitoring-user se recrean y terminan bien
- [x] #3 Un dump lógico lanzado a mano termina bien
- [x] #4 Authelia arranca y el login sigue funcionando
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
PR #486 (`c64ee14`).

- Los scripts exigen el host junto al resto de variables obligatorias; `logical-prune` pierde el comentario que hablaba de sobreescribir `LOGICAL_DIR`. Todos pasan `bash -n`.
- El jsonnet pasa el nombre corto del Service (`postgres`, `mariadb`, `http://couchdb:5984`), que resuelve porque los Jobs corren en `databases`, y `LOGICAL_DIR=/backups/logical` derivado del mismo `backupsPath` que monta el volumen.
- Los 15 Jobs de create-user y create-monitoring-user se recrearon y terminaron bien. Un `postgres-logical-dump` lanzado a mano (`manual-dump-check`, borrado después; su dump extra lo poda el GFS) terminó bien. `logical-prune` y `restore` solo se validaron con `bash -n` y el env del manifiesto; el prune corre esta noche a las 4:00.
- Authelia renderizó las 7 contraseñas y arrancó ("Startup complete"). El `chown: /config/users_database.yml: Read-only file system` ya salía antes.
- Cerrada con el OK del usuario sin un login explícito tras el cambio; Authelia arrancó con las 7 contraseñas renderizadas.
<!-- SECTION:NOTES:END -->
