---
title: "Migrar sonarr, radarr, lidarr, prowlarr, bazarr y cleanuparr de SQLite a Postgres"
status: In Progress
priority: 2
labels:
  - databases
  - backup
  - arr
parent:
references:
  - "[[Backup de data a cold-data]]"
  - "[[Backup lógico de MariaDB con retención GFS]]"
  - https://wiki.servarr.com/sonarr/postgres-setup
  - https://wiki.servarr.com/sonarr/environment-variables
  - https://wiki.bazarr.media/Additional-Configuration/PostgreSQL-Database/
  - https://cleanuparr.github.io/docs/installation/database/
created_date: 2026-12-21 08:53
---

## Description

## 📌 TLDR

Pasar las 6 apps de la familia arr que soportan Postgres de forma oficial (sonarr, radarr, lidarr, prowlarr, bazarr y cleanuparr) de SQLite en `/data` al Postgres compartido. Así entran en el dump lógico diario con retención GFS, y la copia de `/data` deja de tener que cubrir sus BBDD.

## 🎯 Contexto funcional

Las BBDD de estas apps (lidarr.db pesa 576 MB) viven en el NVMe de `/data`, que no tiene redundancia ni backup. Sus backups automáticos (un zip semanal, y diario en bazarr) se guardan en ese mismo disco y no se pueden desactivar: Sonarr limita el intervalo a entre 1 y 7 días. En Postgres quedarían cubiertas por `postgres-logical-dump` sin hacer nada más.

Han quedado fuera, porque solo soportan SQLite: jellyfin, navidrome, beets y slskd. Eso, junto con CouchDB, queda para la copia de `/data` con restic ([[Backup de data a cold-data]]).

## ⚙️ Contexto técnico

- **Servarr (sonarr, radarr, lidarr y prowlarr)**: se configuran con las variables `<APP>__POSTGRES__HOST`, `__PORT`, `__USER`, `__PASSWORD`, `__MAINDB` y `__LOGDB`. Usan dos BBDD, `main` y `log`. Hay que arrancar la app una vez contra Postgres para que cree el esquema y después cargar los datos con `pgloader --with "quote identifiers" --with "data only"`.
- **Bazarr**: se configura con las variables `POSTGRES_ENABLED`, `POSTGRES_HOST`, `POSTGRES_PORT`, `POSTGRES_DATABASE`, `POSTGRES_USERNAME` y `POSTGRES_PASSWORD`. Antes de usar `pgloader` hay que vaciar `system`, `table_settings_languages` y `table_settings_notifier`, y forzar el tipo de las columnas `timestamp` con `--cast`.
- **Cleanuparr**: se configura con `DATABASE_PROVIDER=postgres` y las variables `POSTGRES_HOST`, `POSTGRES_PORT`, `POSTGRES_USER`, `POSTGRES_PASS` y `POSTGRES_DB`. Trae su propia migración, `./Cleanuparr migrate-to-postgres`, que copia los esquemas `data`, `events` y `users` en una sola transacción y se ejecuta con la app parada.
- **Usuarios y contraseñas**: uno por app en `PostgresUser`, con su contraseña sellada en ámbito cluster-wide (skill `add-new-ddbb-user`). Cada app lee la contraseña con `SealedSecret(db.password())`.

## Acceptance Criteria

- [ ] #1 Las 6 apps se conectan al Postgres compartido mediante variables de entorno, con un usuario y una contraseña sellada por app (resuelto lo de las dos BBDD `main` y `log` de los arr)
- [ ] #2 Datos actuales migrados sin pérdida: `pgloader` en los arr y Bazarr, y `migrate-to-postgres` en Cleanuparr (series, películas, artistas, historial, indexers, perfiles)
- [ ] #3 Las BBDD nuevas aparecen en el `postgres-logical-dump` diario y se restaura al menos una con `postgres-restore`
- [ ] #4 Los `.db` antiguos se conservan como vuelta atrás hasta comprobar que todo funciona, y luego se borran

## Implementation Plan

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

## Implementation Notes
