---
title: "Backup de /data a /cold-data"
status: To Do
priority: 1
labels:
  - backup
  - databases
  - reliability
parent:
dependencies: []
references:
  - "[[Auditoría de recursos sin uso]]"
  - "[[Añadir CronJob de backup para CouchDB]]"
  - "[[Backup lógico por BBDD (pg_dump) con retención GFS alineada a snapper]]"
  - "repo system: backlog/tasks/nas-25.6 - Implementar backup off-site con restic o borgbackup"
created_date: 2026-12-13 13:00
---

## Description

## 📌 TLDR

`/data` (el NVMe con el estado de todas las apps) no tiene ningún backup ni redundancia: si el disco falla se pierden las BBDD y la config de casi todo. Copiarlo de forma periódica y consistente a `/cold-data` (btrfs en espejo), con las BBDD volcadas en caliente de forma consistente.

## 🎯 Contexto funcional

Comprobado el 2026-12-13 al revisar la auditoría de recursos sin uso:

- **Clúster**: los únicos backups son `postgres-logical-dump` (dump lógico diario a `/cold-data/postgres-backups`), `minecraft-backup` y `facturascripts-myfiles-backup`.
- **NAS (NixOS)**: no hay cron ni restic/borg. Timers: watchdog del UPS, snapper, logrotate, fstrim y `gdrive-sync-dani` (bisync de la carpeta `Crítico` de SFTPGo con Google Drive). Snapper solo cubre 6 subvolúmenes de `/cold-data` (immich, sftpgo, media, git, contabilidad, grimmory).
- **Repo `system`**: nada que copie `/data`. La copia fuera del NAS ya tiene su tarea, NAS-25.6 (To Do), que depende de tener antes una copia local consistente.

`/data` es un único NVMe (`/dev/nvme0n1p2`, subvolumen `@` de la raíz) con ~58 GB de estado:

| Ruta | Tamaño | Backup hoy |
|---|---|---|
| `/data/jellyfin` | 22 G | no |
| `/data/victoriametrics` | 17 G | no (prescindible) |
| `/data/arr` (BBDD SQLite y config de sonarr/radarr/lidarr/prowlarr…) | 5.6 G | no |
| `/data/postgres` | 4.2 G | sí (dump lógico diario) |
| `/data/minecraft` | 2.7 G | sí (CronJob propio) |
| `/data/couchdb` (vault de Obsidian, 115k docs) | 2.3 G | no (solo réplicas de los dispositivos) |
| `/data/immich` | 2.1 G | no (las fotos sí están en `/cold-data`) |
| `/data/loki` | 1.2 G | no (prescindible) |
| `/data/navidrome` (valoraciones, playlists) | 329 M | no |
| `/data/mariadb` (grimmory, 73 tablas) | 198 M | no |
| `/data/facturascripts` | 25 M | solo `myfiles` |

`/cold-data` es un btrfs de 4 discos con los datos en espejo, así que es un destino razonable para la copia local; la copia fuera del NAS queda para NAS-25.6.

## ⚙️ Contexto técnico

Opciones a evaluar:

1. **Snapshots btrfs de `/data` + `btrfs send | receive` a `/cold-data`** (p. ej. con btrbk desde NixOS): copia incremental barata del árbol completo. Requiere que `/data` sea un subvolumen propio (hoy es un directorio dentro de `@`) y no es consistente para BBDD en caliente.
2. **restic de `/data` a un repo en `/cold-data`** desde un timer de NixOS: dedupe y retención; también reutilizable para NAS-25.6 con otro backend.

En ambos casos, las BBDD en caliente necesitan un volcado consistente antes de la copia (o excluir su directorio y copiar solo el dump):

- **Postgres**: ya cubierto por el dump lógico.
- **MariaDB**: CronJob `mariadb-dump --single-transaction` por BBDD a `/cold-data`, con el mismo patrón y retención que Postgres.
- **CouchDB**: [[Añadir CronJob de backup para CouchDB]] (To Do), que entra en esta tarea.
- **SQLite de las apps** (arr, jellyfin, navidrome…): `sqlite3 .backup` o snapshot btrfs (consistente a nivel de crash, suficiente para SQLite en WAL).

Decidir también qué se excluye (victoriametrics, loki, cachés de jellyfin/immich) y la retención, alineada con snapper.

## Acceptance Criteria

- [ ] #1 Todo `/data` que no sea prescindible se copia de forma periódica a `/cold-data`, con retención y limpieza
- [ ] #2 MariaDB y CouchDB tienen un volcado consistente incluido en el backup
- [ ] #3 Restauración probada de al menos una app con SQLite y de la BBDD de MariaDB
- [ ] #4 Runbook de restauración en `docs/nas-k3s/Docs/`

## Implementation Plan

## Implementation Notes
