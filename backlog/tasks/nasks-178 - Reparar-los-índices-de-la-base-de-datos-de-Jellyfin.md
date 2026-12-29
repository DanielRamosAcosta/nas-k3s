---
id: NASKS-178
title: Reparar los índices de la base de datos de Jellyfin
status: To Do
assignee: []
created_date: 2026-12-20 10:43
labels:
  - jellyfin
  - database
dependencies: []
references:
  - NASKS-116
priority: low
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
- [ ] #1 Antes de tocarla, hay copia de `jellyfin.db` (copia del fichero o snapshot btrfs)
- [ ] #2 Con Jellyfin parado, `PRAGMA integrity_check` detecta los índices inconsistentes, y tras el `REINDEX` devuelve `ok`
- [ ] #3 Jellyfin arranca, el login SSO funciona y la biblioteca sigue igual (361 películas, 34 series y 1515 episodios)
<!-- AC:END -->
