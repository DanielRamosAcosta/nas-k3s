---
title: "Backup lógico de MariaDB con retención GFS"
status: In Progress
priority: 1
labels:
  - backup
  - databases
  - reliability
parent: "[[Backup de data a cold-data]]"
references:
  - "[[Backup lógico por BBDD (pg_dump) con retención GFS alineada a snapper]]"
  - src/main/kotlin/namespaces/databases/postgres/Backups.kt
  - src/main/resources/databases/postgres/logical-prune.sh
created_date: 2026-12-20 22:48
---

## Description

## 📌 TLDR

MariaDB (hoy solo la BBDD de grimmory) no tiene ningún backup. Darle el mismo dump lógico diario, la misma retención GFS y el mismo restore por BBDD que ya tiene Postgres, con un único pruner compartido por las dos.

## 🎯 Contexto funcional

`/data/mariadb` vive en el NVMe, que no tiene redundancia, y snapper solo cubre subvolúmenes de `/cold-data`. Si el disco falla se pierde la BBDD de grimmory (unos 198 MB y 73 tablas). Es la parte MariaDB de [[Backup de data a cold-data]].

Postgres ya rota en GFS (7 diarios, 4 semanales y 6 mensuales, alineado con snapper), así que no hay que cambiar su política, solo compartirla.

## ⚙️ Contexto técnico

- Mismo patrón que `postgres/Backups.kt`: los CronJobs `logical-dump`, `logical-prune` y `restore` (este último manual), montando `ColdData("backups")` (`/cold-data/mariadb/backups`, que hay que crear en el host).
- Dump: `mariadb-dump --single-transaction` por BBDD, descubriendo las BBDD con `SHOW DATABASES` y excluyendo las de sistema (`information_schema`, `performance_schema`, `mysql` y `sys`). Escribe a `.sql.gz.tmp` y luego hace `mv`.
- Prune: `logical-prune.sh` ya es agnóstico del motor (solo mira `<db>/*-YYYYMMDD-HHMMSS.sql.gz`), así que se mueve a un recurso compartido y lo usan las dos BBDD.
- Restore: se dispara por el nombre del pod (`restore-<db>-<latest|YYYYMMDD>`). Antes hace un dump de seguridad en `_pre-restore/` y comprueba que no haya conexiones activas con `information_schema.processlist`.
- Fuera de alcance: el marcador de frescura `backup_log`. Una alerta de backup viejo para las dos BBDD (por ejemplo, con la última ejecución correcta del CronJob en kube-state-metrics) iría en otra tarea.

## Acceptance Criteria

- [ ] #1 CronJob diario `mariadb-logical-dump`: vuelca cada BBDD de usuario con `mariadb-dump --single-transaction` a `.sql.gz` en `/cold-data/mariadb/backups/logical/<db>/`, con descubrimiento automático de BBDD (excluyendo las de sistema) y escritura atómica
- [ ] #2 CronJob `mariadb-logical-prune` con la misma retención GFS que Postgres (7/4/6), usando un único script de prune compartido por las dos BBDD
- [ ] #3 CronJob manual `mariadb-restore` (`kubectl create job restore-<db>-<latest|YYYYMMDD> --from=cronjob/mariadb-restore`), con dump de seguridad `_pre-restore/` y abortando si hay conexiones activas
- [ ] #4 Verificado en real: un dump de grimmory aparece en `/cold-data`, el prune lo conserva y se restaura sobre una BBDD temporal
- [ ] #5 `golden-master.sh` muestra diff solo en `mariadb` (y en `postgres` únicamente si cambia el ConfigMap del pruner compartido)

## Implementation Plan

1. Mover `logical-prune.sh` a `resources/databases/` (común) y sacar `LogicalBackups(image) { conexión }` a `namespaces/databases/LogicalBackups.kt`: dump diario a la 1:00, prune GFS a las 4:00 y restore manual, montando `ColdData("backups")`. Postgres pasa a usarlo.
2. DSL: `Resource(directory, fileName)` para recursos compartidos y una sobrecarga de `ScriptCronJob` que acepta un `ConfigMapRef`.
3. MariaDB: `logical-dump.sh` y `restore.sh` propios, con la contraseña por `MYSQL_PWD` (sale de `MYSQL_ROOT_PASSWORD`) y conexión por TCP al Service.
4. Host: `sudo mkdir -p /cold-data/mariadb/backups` (hostPath `Directory`, root:root, como Postgres). Hecho el 20-12.
5. Desplegar y verificar en real: `kubectl create job --from=cronjob/mariadb-logical-dump`, después el prune y un restore sobre una BBDD temporal.

## Implementation Notes
