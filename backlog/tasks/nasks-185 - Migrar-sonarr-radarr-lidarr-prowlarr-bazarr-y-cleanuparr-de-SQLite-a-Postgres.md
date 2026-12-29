---
id: NASKS-185
title: Migrar sonarr, radarr, lidarr, prowlarr, bazarr y cleanuparr de SQLite a Postgres
status: Done
assignee: []
created_date: 2026-12-21 08:53
labels:
  - databases
  - backup
  - arr
dependencies: []
references:
  - NASKS-149
  - NASKS-184
  - https://wiki.servarr.com/sonarr/postgres-setup
  - https://wiki.servarr.com/sonarr/environment-variables
  - https://wiki.bazarr.media/Additional-Configuration/PostgreSQL-Database/
  - https://cleanuparr.github.io/docs/installation/database/
priority: medium
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Pasar las 6 apps de la familia arr que soportan Postgres de forma oficial (sonarr, radarr, lidarr, prowlarr, bazarr y cleanuparr) de SQLite en `/data` al Postgres compartido. Así entran en el dump lógico diario con retención GFS, y la copia de `/data` deja de tener que cubrir sus BBDD.

## 🎯 Contexto funcional

Las BBDD de estas apps (lidarr.db pesa 576 MB) viven en el NVMe de `/data`, que no tiene redundancia ni backup. Sus backups automáticos (un zip semanal, y diario en bazarr) se guardan en ese mismo disco y no se pueden desactivar: Sonarr limita el intervalo a entre 1 y 7 días. En Postgres quedarían cubiertas por `postgres-logical-dump` sin hacer nada más.

Han quedado fuera, porque solo soportan SQLite: jellyfin, navidrome, beets y slskd. Eso, junto con CouchDB, queda para la copia de `/data` con restic (NASKS-149 (Backup de data a cold-data)).

## ⚙️ Contexto técnico

- **Servarr (sonarr, radarr, lidarr y prowlarr)**: se configuran con las variables `<APP>__POSTGRES__HOST`, `__PORT`, `__USER`, `__PASSWORD`, `__MAINDB` y `__LOGDB`. Usan dos BBDD, `main` y `log`. Hay que arrancar la app una vez contra Postgres para que cree el esquema y después cargar los datos con `pgloader --with "quote identifiers" --with "data only"`.
- **Bazarr**: se configura con las variables `POSTGRES_ENABLED`, `POSTGRES_HOST`, `POSTGRES_PORT`, `POSTGRES_DATABASE`, `POSTGRES_USERNAME` y `POSTGRES_PASSWORD`. Antes de usar `pgloader` hay que vaciar `system`, `table_settings_languages` y `table_settings_notifier`, y forzar el tipo de las columnas `timestamp` con `--cast`.
- **Cleanuparr**: se configura con `DATABASE_PROVIDER=postgres` y las variables `POSTGRES_HOST`, `POSTGRES_PORT`, `POSTGRES_USER`, `POSTGRES_PASS` y `POSTGRES_DB`. Trae su propia migración, `./Cleanuparr migrate-to-postgres`, que copia los esquemas `data`, `events` y `users` en una sola transacción y se ejecuta con la app parada.
- **Usuarios y contraseñas**: uno por app en `PostgresUser`, con su contraseña sellada en ámbito cluster-wide (skill `add-new-ddbb-user`). Cada app lee la contraseña con `SealedSecret(db.password())`.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Las 6 apps se conectan al Postgres compartido mediante variables de entorno, con un usuario y una contraseña sellada por app (resuelto lo de las dos BBDD `main` y `log` de los arr)
- [x] #2 Datos actuales migrados sin pérdida: `pgloader` en los arr y Bazarr, y `migrate-to-postgres` en Cleanuparr (series, películas, artistas, historial, indexers, perfiles)
- [x] #3 Las BBDD nuevas aparecen en el `postgres-logical-dump` diario y se restaura al menos una con `postgres-restore`
- [x] #4 Los `.db` antiguos se conservan como vuelta atrás hasta comprobar que todo funciona, y luego se borran
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Argo CD tiene `selfHeal` y los Deployments fijan `replicas: 1`, así que un `kubectl scale 0` se deshace solo. Por eso la parada va por git, en dos PRs:

1. **PR 1 (cambio de BBDD y parada)**:
   - `create-user.sh` acepta varias BBDD por usuario (variable `DATABASES`).
   - 6 entradas nuevas en `PostgresUser`. Los cuatro Servarr llevan además `<app>_log`, porque `main` y `log` no pueden compartir BBDD: las dos tienen su propia tabla `VersionInfo`. Los nombres van sin guion, porque el restore extrae la BBDD del nombre del pod partiéndolo por guiones.
   - Las 6 apps pasan a las variables de Postgres con `replicas = 0`, así que se paran limpias y su SQLite queda congelada y consistente.
2. **Migración a mano, app a app**, con pods puntuales en `arr`:
   1. **Esquema**: se arranca la imagen de la app contra Postgres con un `emptyDir` en `/config`, para que nadie más hable con ella, y se espera a que termine las migraciones.
   2. **Datos semilla**: se borran con los `DELETE` que indica la guía de cada app. Sonarr: QualityProfiles, QualityDefinitions, DelayProfiles, Metadata, Config, VersionInfo y ScheduledTasks. Radarr: los cuatro primeros. Lidarr: esos cuatro más MetadataProfiles. Prowlarr: ninguno. Bazarr: system, table_settings_languages y table_settings_notifier.
   3. **Datos**: `pgloader --with "quote identifiers" --with "data only"` desde el `.db` montado en solo lectura. En Bazarr, con los `--cast` de los `timestamp`.
   4. **Secuencias**: se ponen a `MAX(id) + 1`, recorriendo todas las secuencias de forma genérica.
   5. **Cleanuparr**: `./Cleanuparr migrate-to-postgres` con su `/config` montado.
3. **PR 2**: `replicas` vuelve a 1 y se comprueba que las apps arrancan con sus datos y que la UI, el historial, los indexers y las integraciones entre apps funcionan.
4. Se comprueba el dump y el restore de las BBDD nuevas, y después se borran los `.db` antiguos.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Hecho el 21-12-2026 con las PRs #548 (BBDD y apps paradas) y #549 (arranque).

- **Copia previa**: con las apps ya paradas, los `.db` se copiaron a `/cold-data/arr-sqlite-premigration-20261221`. No había `-wal` ni `-shm`, así que el cierre fue limpio.
- **Esquema**: lo creó la propia app en un pod puntual con `/config` en un `emptyDir`. Antes de cargar se comprobó que la versión de esquema coincidía con la del SQLite (VersionInfo: Sonarr 217, Radarr 243, Lidarr 81, Prowlarr 44; alembic de Bazarr: `3b8e5d1a7f20`).
- **Datos semilla**: en vez de los `DELETE` de cada guía se hizo `TRUNCATE` de todas las tablas, porque todo viene del SQLite. Así no hay choques en tablas que la guía no menciona, como `Config` o `ScheduledTasks` en Prowlarr.
- **pgloader**: no puede abrir un `.db` en modo WAL montado en solo lectura (`CANTOPEN`), porque SQLite necesita crear el `-shm` incluso para leer. Se resolvió con un init container que copia el `.db` a un `emptyDir`.
- **Resultados de pgloader**: Prowlarr, 17.184 filas; Sonarr, 30.979; Radarr, 50.653; Lidarr, 614.310 (437 MB en 16 s); Bazarr, 11.664 (con los `--cast` de los `timestamp`). Ningún error, y después las secuencias se pusieron a `MAX + 1` de forma genérica.
- **Recuentos**: idénticos tabla a tabla entre SQLite y Postgres en las 5 apps.
- **Cleanuparr**: `./Cleanuparr migrate-to-postgres` con su `/config` montado. Copió los esquemas `public`, `events` y `users`; los recuentos coinciden (strikes 517, events 1.189, users 1).
- **Tras arrancar**: las APIs responden con `databaseType: postgreSQL 17.6`, y hay 39 series, 418 películas, 173 artistas y 3 indexers.
  - Los avisos de salud de Radarr (indexer «Milnueve» caído desde hace más de 6 h) y de Lidarr (0 indexers y 0 clientes de descarga) ya existían en el SQLite original.
  - El aviso `libgssapi_krb5.so.2` es Npgsql buscando Kerberos; no afecta.
  - Cleanuparr dio un timeout contra Sonarr durante el arranque y a las 09:27 ya lo marcaba Healthy.
- **Backup (#3)**: el `postgres-logical-dump` recoge las 10 BBDD nuevas (lidarr: 147 MB). El restore de `prowlarr` sobre una BBDD temporal dio los mismos recuentos en las 20 tablas, y después se borró esa BBDD.
- **Limpieza (#4)**: el 21-12, después de que el usuario confirmara que las apps van bien, se borraron los `.db` antiguos (con sus `-shm`/`-wal` y los `logs.db`) de las 6 apps, la copia `/cold-data/arr-sqlite-premigration-20261221` y los restos del restore de prueba (`prowlarrshadow`). En `/data/cleanuparr` se conservan las claves (`DataProtection-Keys`, `jwt-key.bin`). Antes de borrar se comprobó que ningún `.db` se había modificado desde que las apps arrancaron sobre Postgres.
<!-- SECTION:NOTES:END -->
