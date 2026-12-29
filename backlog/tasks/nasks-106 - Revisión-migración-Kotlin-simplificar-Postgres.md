---
id: NASKS-106
title: Revisión migración Kotlin - simplificar Postgres
status: Done
assignee: []
created_date: 2026-11-29 15:30
labels:
  - kotlin-migration-review
  - postgres
dependencies: []
priority: medium
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Quitar el backup físico de Postgres (`pg_basebackup` + archivado WAL) y quedarse solo con los dumps lógicos por BBDD. Así Postgres corre con la configuración de la imagen tal cual: sin init container, sin `pg_hba.conf` propio, sin parámetros de archivado y sin la regla de replicación `trust` abierta a todo el clúster.

## 🎯 Contexto funcional

Durante la migración Tanka → cdk8s la regla es que la salida sea **idéntica** a la de producción (golden master, `migration/golden-master.sh`). Mezclar "migrar" con "mejorar comportamiento" haría imposible distinguir un diff accidental de uno intencionado, así que estos cambios se hacen **aparte**: primero en Tanka (`main`) y luego se portan a la rama de cdk8s.

Al revisar `Postgres.kt` aparecieron cosas que cuestan de leer o que sobran:

- Un init container con un `Command` críptico (`cat ... > ... && cat ... > ...`) que copia config al data dir en cada arranque.
- Un `pg_hba.conf` de 132 líneas del que solo 8 son reglas, y 7 de ellas coinciden con las que ya trae la imagen.
- Una regla `host replication all 10.0.0.0/8 trust` que deja a cualquier pod sacar una copia completa de la BD sin contraseña.

Todo eso existe **solo** para el backup físico. Revisándolo resulta que ese backup no aporta lo que se esperaba de él.

## ⚙️ Contexto técnico

**Decisión: quedarse solo con el backup lógico.** `pg_dump` y `pg_basebackup` son igual de "nativos". La diferencia es que el físico no se gestiona solo: Postgres solo ejecuta el `archive_command` por cada segmento WAL, y todo lo demás era código nuestro.

- **El `archive_command`.** Es el `cp` de ejemplo de la documentación, que no hace `fsync`.
- **La retención.** Scripts propios: `postgres.backup.sh` y `postgres.cleanup.sh`.
- **La restauración.** Restaurar a un punto en el tiempo (PITR) es manual, no tenía runbook y nunca se había probado.

Además, el backup físico:
- Solo restaura el clúster entero, nunca una BBDD suelta.
- No sobrevive a un cambio de versión mayor ni a cambios en las extensiones (vectorchord, pgvecto.rs).
- Ocupaba unos 57 GB: 14 GB de base backups y 43 GB de WAL, por `archive_timeout=300`, que fuerza un segmento de 16 MB cada 5 min.

El lógico (`postgres-logical-dump` + `postgres-logical-prune` GFS + `postgres-restore`) es el que se usa de verdad para restaurar. Lo que se pierde es poder recuperar con un margen de 5 minutos: pasa a 24 h. Si algún día hace falta, se haría con una herramienta dedicada (pgBackRest, CloudNativePG), no con scripts `cp`.

**Ojo con la imagen `ghcr.io/immich-app/postgres`:** arranca con `CMD postgres -c config_file=/etc/postgresql/postgresql.conf`, un fichero que genera la imagen y que carga `shared_preload_libraries = 'vchord.so, vectors.so'`. No hay que poner `args` (reemplazarían el CMD) ni montar nada en `/etc/postgresql`.

**Estado fuera de git (hostPath `/data/postgres/data`):** el init container dejó en el data dir un `postgresql.auto.conf` con los parámetros de archivado y un `pg_hba.conf` con la regla `trust`. Sin init container nadie los sobrescribe, pero Postgres los sigue leyendo, así que hay que limpiarlos a mano.

Código afectado: `lib/databases/postgres/` (Tanka). En cdk8s: `src/main/kotlin/databases/postgres/` (`Postgres.kt`, `Backups.kt`) y `src/main/resources/databases/postgres/`.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Backups lógicos verificados antes del cambio: las 12 BBDD tienen dump del día, íntegro y completo, y una restauración de prueba cuadra con el original
- [x] #2 Postgres sin config propia: fuera el init container, sus volúmenes, los ConfigMaps `postgresql-auto-conf`/`pg-hba-conf` y los ficheros `postgres.config.conf`/`postgres.hba.conf`; el contenedor usa el CMD de la imagen
- [x] #3 Fuera el backup físico: CronJobs `postgres-base-backup` y `postgres-backup-cleanup`, sus scripts y ConfigMaps
- [x] #4 Data dir limpio: `postgresql.auto.conf` vacío (`archive_mode` vuelve a `off`) y `pg_hba.conf` igual al de la imagen, sin la regla de replicación `trust`
- [x] #5 Postgres y sus apps sanos tras el despliegue, y el siguiente `postgres-logical-dump` termina OK
- [x] #6 Sin restos: `/cold-data/postgres-backups/{base,wal_archive}` borrados y sin referencias en código ni docs vigentes
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Verificar los dumps lógicos (#1): `backup_log`, jobs, `gzip -t` + marca `dump complete` en el último dump de cada BBDD, y restaurar authelia en una BBDD temporal comparando filas.
2. `postgres.libsonnet` (#2, #3): quitar el init container, los volúmenes, `backupConfig`, `pgHbaConfig`, `baseBackupCron`, `cleanupCron` y sus ConfigMaps de scripts; borrar `postgres.config.conf`, `postgres.hba.conf`, `postgres.backup.sh` y `postgres.cleanup.sh`; actualizar el comentario de `postgres.dump.sh` que lo presentaba como complemento del físico. `backupSecrets` se mantiene porque lo usan el dump y el restore.
3. Justo antes del despliegue (#4): `ALTER SYSTEM RESET ALL` en el pod actual (el init container ya no vuelve a correr) y quitar la regla de replicación `trust` del `pg_hba.conf` del data dir. El reinicio del despliegue arranca ya limpio.
4. Desplegar con `/deploy`. Comprobar `pg_settings` (`archive_mode=off`, sin `sourcefile` del auto.conf), `pg_hba_file_rules`, que ArgoCD haya hecho prune de los recursos, y que no haya errores de conexión en Loki.
5. Lanzar a mano un `postgres-logical-dump` y comprobar que termina OK (#5).
6. Al final (#6): borrar `/cold-data/postgres-backups/{base,wal_archive}`.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Desplegado en la PR #368 (`ae353d8`).

- **Verificación previa de los dumps:** las 12 BBDD tenían dump del 2026-11-29 01:00 registrado en `backup_log`. El último dump de cada una pasa `gzip -t` y termina con `PostgreSQL database dump complete`. Al comprobarlo, desde Postgres 17.6 la última línea del dump es `\unrestrict <token>`, así que la marca hay que buscarla en las últimas ~8 líneas, no en las 3 últimas. Restaurado `authelia` en una BBDD temporal: 25/25 tablas con el mismo número de filas. La BBDD temporal se borró después.
- **Limpieza del data dir antes del merge:** `ALTER SYSTEM RESET ALL` deja `postgresql.auto.conf` vacío. La regla `trust` se quitó del `pg_hba.conf` del data dir con `gosu postgres sed -i` (para conservar el propietario) más `pg_reload_conf()`, así que se cerró en caliente.
- **Después del despliegue:**
  - `pg_settings` da `archive_mode=off`, `archive_timeout=0`, `max_wal_senders=10` y `wal_level=replica`, todos con `source=default`.
  - El proceso arranca con el CMD de la imagen (`postgres -c config_file=/etc/postgresql/postgresql.conf`) y `shared_preload_libraries` carga `vchord.so, vectors.so`.
  - ArgoCD borró del clúster los 2 CronJobs y los 4 ConfigMaps.
  - El dump lógico lanzado a mano termina OK para las 12 BBDD.
- **Impacto del reinicio:** en Loki, los únicos errores de conexión al 5432 son 2 de immich durante los segundos de reinicio. `crowdsec-lapi` falló una vez en ese mismo momento y se recuperó solo.
- **Disco:** borrados `/cold-data/postgres-backups/base` (14 GB) y `wal_archive` (43 GB). En ese directorio quedan `logical/` y los ficheros `*-pre2026-*` de julio, que no se tocaron.
- **Pendiente en la rama cdk8s:** portar el mismo cambio (`Postgres.kt` sin init container, `args` ni montajes extra; `Backups.kt` sin los dos CronJobs; fuera `pg_hba.conf` y `postgresql.auto.conf` de resources) y regenerar el golden.
<!-- SECTION:NOTES:END -->
