---
id: NASKS-149.1
title: Backup nocturno de las bases SQLite con restic
status: Done
assignee: []
created_date: '2026-12-30T17:47:34Z'
updated_date: '2026-12-31T13:56:03Z'
field_updated_at:
  status: '2026-12-31T13:56:03.730Z'
  content: '2026-12-31T13:56:03.730Z'
labels:
  - backup
  - databases
  - reliability
dependencies:
  - NASKS-178
references:
  - https://www.sqlite.org/howtocorrupt.html
  - src/main/kotlin/namespaces/databases/Backups.kt
parent_task_id: NASKS-149
priority: high
ordinal: 89000
workflow_history:
  - at: '2026-12-30T17:47:34Z'
    status: To Do
  - at: '2026-12-30T17:48:14Z'
    from: To Do
    status: In Progress
  - at: '2026-12-30T19:58:22Z'
    checked: {ac: [2, 3, 4, 5]}
  - at: '2026-12-31T13:56:03Z'
    from: In Progress
    status: Done
    checked: {ac: [1]}
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Copiar cada noche las bases SQLite de Jellyfin, Navidrome y beets a `/cold-data`, sin parar las apps, con la misma retención GFS que Postgres y MariaDB.

## 🎯 Contexto funcional

Estas tres bases viven solo en `/data`, un NVMe sin redundancia ni backup. Ahí están los usuarios, lo visto y las colecciones de Jellyfin; los usuarios, valoraciones, listas y escuchas de Navidrome; y la biblioteca de beets. Entre las tres suman unos 116 MB. Es la parte SQLite de NASKS-149 (Backup de data a cold-data).

La base de Jellyfin no basta para recuperarlo entero: las bibliotecas, los plugins y su configuración están en ficheros. Eso se llevará al repo en otra tarea.

Fuera de alcance: slskd (solo historial), CouchDB (NASKS-72), las alertas de backup fallido y la copia fuera del NAS.

## ⚙️ Contexto técnico

- Copiar el fichero de una base en uso puede dar una copia corrupta (https://www.sqlite.org/howtocorrupt.html). Se usa `sqlite3 .backup`, la API de backup en caliente, y se pasa `PRAGMA integrity_check` a la copia antes de publicarla.
- Una app `sqlite` en el namespace `databases` reúne las bases que declara cada app, igual que Authelia reúne los clientes OIDC.
- Se guardan en un repositorio restic (`/cold-data/sqlite/restic`), con la misma contraseña y retención (7 diarias, 4 semanales y 6 mensuales) que Minecraft, Postgres y MariaDB.
- La base de Jellyfin tenía dos índices dañados, ya reparados (NASKS-178).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Cada noche se guardan en restic (/cold-data/sqlite/restic) las bases de Jellyfin, Navidrome y beets sin parar las apps
- [x] #2 Una copia que no pasa integrity_check no se guarda, no impide guardar las demás y deja el job en error
- [x] #3 La retención es de 7 diarias, 4 semanales y 6 mensuales
- [x] #4 Restauración probada: un Navidrome temporal arranca con su copia y conserva usuarios, listas y valoraciones; las copias de Jellyfin y beets se abren y sus recuentos coinciden
- [x] #5 Guía de restauración en backlog/docs/
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Reparar la base de Jellyfin (NASKS-178). Hecho.
2. App `sqlite` en `databases`, que reúne las bases que declaran las apps (`UsesSqlite`) y usa el backup con restic común (NASKS-149.2).
3. Crear `/cold-data/sqlite/restic` en el NAS y desplegar.
4. Lanzar el backup a mano, probar la restauración y completar la guía.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Implementado en local el 30-12-2026, sin desplegar. Probado en pods temporales con bases falsas: copia íntegra con escrituras a la vez y con la base bloqueada, y bases dañadas o inexistentes, que no se guardan y dejan el job en error.

Desplegado el 30-12-2026 (PR #619). Primera copia lanzada a mano: las tres bases guardadas (35 MB en restic). Un Navidrome temporal arranca con su copia, y los recuentos de las tres bases coinciden con los reales. Queda ver la primera ejecución programada (01:00 UTC del 31-12).

- **Primera ejecución programada (31-12, 01:00 UTC):** Jellyfin, Navidrome y beets copiadas en 12 segundos, sin errores.
<!-- SECTION:NOTES:END -->
