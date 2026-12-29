---
id: NASKS-184
title: Backup lógico de MariaDB con retención GFS
status: Done
assignee: []
created_date: 2026-12-20 22:48
labels:
  - backup
  - databases
  - reliability
dependencies: []
references:
  - NASKS-81
  - src/main/kotlin/namespaces/databases/postgres/Backups.kt
  - src/main/resources/databases/postgres/logical-prune.sh
parent_task_id: NASKS-149
priority: high
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

MariaDB (hoy solo la BBDD de grimmory) no tiene ningún backup. Darle el mismo dump lógico diario, la misma retención GFS y el mismo restore por BBDD que ya tiene Postgres, con un único pruner compartido por las dos.

## 🎯 Contexto funcional

`/data/mariadb` vive en el NVMe, que no tiene redundancia, y snapper solo cubre subvolúmenes de `/cold-data`. Si el disco falla se pierde la BBDD de grimmory (unos 198 MB y 73 tablas). Es la parte MariaDB de NASKS-149 (Backup de data a cold-data).

Postgres ya rota en GFS (7 diarios, 4 semanales y 6 mensuales, alineado con snapper), así que no hay que cambiar su política, solo compartirla.

## ⚙️ Contexto técnico

- Mismo patrón que `postgres/Backups.kt`: los CronJobs `logical-dump`, `logical-prune` y `restore` (este último manual), montando `ColdData("backups")` (`/cold-data/mariadb/backups`, que hay que crear en el host).
- Dump: `mariadb-dump --single-transaction` por BBDD, descubriendo las BBDD con `SHOW DATABASES` y excluyendo las de sistema (`information_schema`, `performance_schema`, `mysql` y `sys`). Escribe a `.sql.gz.tmp` y luego hace `mv`.
- Prune: `logical-prune.sh` ya es agnóstico del motor (solo mira `<db>/*-YYYYMMDD-HHMMSS.sql.gz`), así que se mueve a un recurso compartido y lo usan las dos BBDD.
- Restore: se dispara por el nombre del pod (`restore-<db>-<latest|YYYYMMDD>`). Antes hace un dump de seguridad en `_pre-restore/` y comprueba que no haya conexiones activas con `information_schema.processlist`.
- Fuera de alcance: el marcador de frescura `backup_log`. Una alerta de backup viejo para las dos BBDD (por ejemplo, con la última ejecución correcta del CronJob en kube-state-metrics) iría en otra tarea.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 CronJob diario `mariadb-logical-dump`: vuelca cada BBDD de usuario con `mariadb-dump --single-transaction` a `.sql.gz` en `/cold-data/mariadb/backups/logical/<db>/`, con descubrimiento automático de BBDD (excluyendo las de sistema) y escritura atómica
- [x] #2 CronJob `mariadb-logical-prune` con la misma retención GFS que Postgres (7/4/6), usando un único script de prune compartido por las dos BBDD
- [x] #3 CronJob manual `mariadb-restore` (`kubectl create job restore-<db>-<latest|YYYYMMDD> --from=cronjob/mariadb-restore`), con dump de seguridad `_pre-restore/` y abortando si hay conexiones activas
- [x] #4 Verificado en real: un dump de grimmory aparece en `/cold-data`, el prune lo conserva y se restaura sobre una BBDD temporal
- [x] #5 `golden-master.sh` muestra diff solo en `mariadb` (y en `postgres` únicamente si cambia el ConfigMap del pruner compartido)
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Mover `logical-prune.sh` a `resources/databases/` (común) y sacar `LogicalBackups(image) { conexión }` a `namespaces/databases/LogicalBackups.kt`: dump diario a la 1:00, prune GFS a las 4:00 y restore manual, montando `ColdData("backups")`. Postgres pasa a usarlo.
2. DSL: `Resource(directory, fileName)` para recursos compartidos y una sobrecarga de `ScriptCronJob` que acepta un `ConfigMapRef`.
3. MariaDB: `logical-dump.sh` y `restore.sh` propios, con la contraseña por `MYSQL_PWD` (sale de `MYSQL_ROOT_PASSWORD`) y conexión por TCP al Service.
4. Host: `sudo mkdir -p /cold-data/mariadb/backups` (hostPath `Directory`, root:root, como Postgres). Hecho el 20-12.
5. Desplegar y verificar en real: `kubectl create job --from=cronjob/mariadb-logical-dump`, después el prune y un restore sobre una BBDD temporal.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Desplegado en la PR #546 (20-12-2026).

- **Pruner compartido**: `Resource(fileName)` busca primero en `<namespace>/<app>/` y, si no está, en `<namespace>/`; falla si está en los dos. Así `logical-prune.sh` vive en `resources/databases/` y lo usan Postgres y MariaDB sin ninguna API extra. `postgres/Backups.kt` se elimina y Postgres llama a `LogicalBackups` directamente.
- **El dump se hace sin `--databases`**, así que no lleva `CREATE DATABASE` ni `USE` y el restore puede cargarlo en cualquier BBDD (la crea si no existe). `--add-drop-table` ya viene en `--opt`, que está activo por defecto.
- **La contraseña va por `MYSQL_PWD`**, sacada de `MYSQL_ROOT_PASSWORD`. Funciona por TCP contra el Service; por socket, `root@localhost` no acepta esa contraseña.
- **Verificación (20-12)**:
  - Dump manual: `grimmory-20261220-232147.sql.gz` (147 KB), con gzip válido y el `Dump completed` al final.
  - Prune: conserva el dump.
  - Restore sobre `grimmoryshadow`: 73 tablas y 94 libros en las dos BBDD.
  - Segundo restore sobre la BBDD ya existente: generó `_pre-restore/` y el selector por fecha (`20261220`) encontró el dump.
  - Guardarraíl: la consulta de conexiones da 1 en `grimmory`, así que abortaría.
  - Limpieza: BBDD temporal y Jobs de prueba borrados.
- **Golden master (#5)**: aparte de los 6 recursos nuevos de `mariadb`, en `postgres` cambió el orden de `PGHOST` en las variables de entorno de dos CronJobs, sin efecto. El ConfigMap del pruner salió idéntico.
- Directorio de prueba `/cold-data/mariadb/backups/logical/grimmoryshadow/` borrado a mano en el host.
- **Loki no tiene las líneas del dump ni del prune** de la prueba: los pods duraron menos de un segundo y Alloy no llegó a leerlos. Las del restore sí están.
<!-- SECTION:NOTES:END -->
