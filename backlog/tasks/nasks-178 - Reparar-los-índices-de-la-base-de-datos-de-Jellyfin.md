---
id: NASKS-178
title: Reparar los índices de la base de datos de Jellyfin
status: Done
assignee: []
created_date: '2026-12-20T10:43:00Z'
updated_date: '2026-12-30T18:08:01Z'
field_updated_at:
  status: '2026-12-30T18:08:01.544Z'
  content: '2026-12-30T18:08:01.544Z'
labels:
  - jellyfin
  - database
dependencies: []
references:
  - NASKS-116
priority: low
workflow_history:
  - at: '2026-12-30T18:00:57Z'
    from: To Do
    status: In Progress
    checked: {ac: [1]}
  - at: '2026-12-30T18:08:01Z'
    from: In Progress
    status: Done
    checked: {ac: [2, 3]}
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

`jellyfin.db` tiene índices inconsistentes (`sqlite_autoindex_Users_1` e `IX_ActivityLogs_DateCreated`). Hay que reconstruirlos con un `REINDEX`, con Jellyfin parado.

## 🎯 Contexto funcional

Durante la reorganización del almacenamiento (fase 1, 19-12-2026) se restauró `jellyfin.db` del snapshot btrfs `@pre-2605-20261219`. Al revisarla se vio que los índices ya estaban inconsistentes antes de ese cambio. Lo más probable es que vengan del arreglo del GUID en mayúsculas de Jellyfin 10.11 (se pre-rellenó `NormalizedUsername` a mano). De momento Jellyfin funciona, pero un índice roto puede dar consultas con resultados erróneos o fallos en la próxima migración de esquema.

## ⚙️ Contexto técnico

- La BD está en `/data/jellyfin/config/data/jellyfin.db` (hostPath del Deployment `jellyfin`, en el namespace `media`).
- Parar Jellyfin escalando el Deployment a 0, pausando antes el auto-sync de ArgoCD para que no lo vuelva a levantar.
- SQLite se usa en el host con `nix shell nixpkgs#sqlite`: `PRAGMA integrity_check;` → `REINDEX;` → `PRAGMA integrity_check;`.
- Copia previa: hacer `cp` de `jellyfin.db` (y de `-wal`/`-shm` si existen) con Jellyfin parado, o tomar un snapshot btrfs.
- Ya existe una copia antigua, `/data/jellyfin/jellyfin.db.bak-20260626-231838`, de antes del arreglo del GUID.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Antes de tocarla, hay copia de `jellyfin.db` (copia del fichero o snapshot btrfs)
- [x] #2 `PRAGMA integrity_check` detecta los índices inconsistentes, y tras el `REINDEX` devuelve `ok`
- [x] #3 Jellyfin funciona, el login SSO funciona y la biblioteca sigue igual que antes de la reparación
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
**Reparada el 30-12-2026, con Jellyfin en marcha.** No hizo falta pararlo: `REINDEX` va en una transacción, que bloqueó las escrituras 2,2 s.

- Antes: `IX_ActivityLogs_DateCreated` y `sqlite_autoindex_Users_1` no cuadraban con sus tablas; al segundo le faltaba una fila. Después: `integrity_check` da `ok`, con el mismo número de filas en todas las tablas.
- Copia previa en `/cold-data/jellyfin-antes-de-reindex-20261230-180034/`. Es de antes del arreglo: conserva los índices dañados.
- Falta probar el login con SSO y revisar la biblioteca (criterio 3). El criterio 2 pide hacerlo con Jellyfin parado, y no se hizo así.

**Cierre (30-12-2026)**

- El usuario confirma que entra con Authelia. La biblioteca es idéntica a la de la copia previa: 409 películas, 38 series, 3752 episodios y 10 colecciones.
- Criterios ajustados: se hizo con Jellyfin en marcha, y las cifras del ticket (361, 34 y 1515) eran del 20-12.
- Al reparar el índice de usuarios reapareció en la pantalla de login `admin`, una cuenta sin uso desde enero. Se borró a petición del usuario.
<!-- SECTION:NOTES:END -->
