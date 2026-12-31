---
id: NASKS-204
title: Borrar las copias previas a la actualización de Jellyfin 12
status: To Do
assignee: []
created_date: '2026-12-31T12:38:14Z'
due_date: '2027-01-14'
labels:
  - jellyfin
  - storage
dependencies: []
references:
  - https://github.com/DanielRamosAcosta/nas-k3s/pull/642
  - NASKS-178
priority: low
type: chore
ordinal: 93000
workflow_history:
  - at: '2026-12-31T12:38:14Z'
    status: To Do
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Borrar de `/cold-data` las dos copias de Jellyfin que se hicieron antes de reparar sus índices (30-12-2026) y antes de subir a la versión 12 (31-12-2026), cuando lleve un par de semanas sin problemas.

## 🎯 Contexto funcional

El 31-12-2026 se actualizó Jellyfin de 10.11.11 a 12.4 para cerrar varios fallos de seguridad. La migración de su base de datos no se puede deshacer, así que antes se copió toda su configuración. Mientras exista, esa copia es la única forma de volver a la 10.11 tal como estaba.

Tras la actualización se comprobó que la biblioteca, los usuarios y lo visto eran idénticos, que el login con Authelia funciona y que el escaneo completo arranca bien. La copia se guarda unos días más por si aparece algo con el uso. Después solo ocupa sitio.

## ⚙️ Contexto técnico

- `/cold-data/jellyfin-antes-de-12-20261231-120022` (3,2 GB):
  - `config/`: la configuración completa, con ajustes, imágenes y base de datos.
  - `jellyfin-ultima.db`: la base justo antes de actualizar.
  - `plugins-viejos/`: los de la 10.11 (SSO 5.0.0.0, TheTVDB 22 y Trakt 30).
  - `plugins-nuevos/`: los de la 12 (SSO 5.1.1, TheTVDB 24 y Trakt 33).
- `/cold-data/jellyfin-antes-de-reindex-20261230-180034` (66 MB): de antes de NASKS-178, conserva los índices dañados.
- La copia nocturna `sqlite-backup` solo guarda `jellyfin.db`, no los ajustes, los plugins ni las imágenes (ver la guía «SQLite — restaurar desde un backup»).
- Contienen datos de usuarios y secretos: no copiarlas fuera del NAS.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Jellyfin 12 lleva al menos dos semanas sin problemas que obliguen a volver a la 10.11
- [ ] #2 Hay una copia nocturna reciente de jellyfin.db hecha ya con la versión 12, y pasa la comprobación de integridad
- [ ] #3 /cold-data/jellyfin-antes-de-12-20261231-120022 ya no existe
- [ ] #4 /cold-data/jellyfin-antes-de-reindex-20261230-180034 ya no existe
<!-- AC:END -->
