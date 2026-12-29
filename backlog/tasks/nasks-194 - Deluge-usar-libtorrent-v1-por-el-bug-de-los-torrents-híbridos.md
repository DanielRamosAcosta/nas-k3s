---
id: NASKS-194
title: Deluge - usar libtorrent v1 por el bug de los torrents híbridos
status: Done
assignee: []
created_date: 2026-12-22 23:57
labels:
  - arr
  - bug
dependencies: []
references:
  - https://github.com/deluge-torrent/deluge/issues/4027
priority: high
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Los magnets de torrents híbridos (v1+v2) se descargan enteros en Deluge pero nunca terminan, y Radarr/Sonarr no los importan. Se cambia la imagen a la variante con libtorrent 1.2, que no usa hashes v2.

## 🎯 Contexto funcional

Una película pedida en Seerr se quedó al 100 % en «Downloading» y hubo que importarla a mano. Le pasaría a cualquier magnet híbrido.

## ⚙️ Contexto técnico

Deluge 2.2.0 indexa los torrents por `info_hash()`. Con libtorrent 2, en un magnet híbrido ese valor pasa del hash v1 al v2 truncado al llegar los metadatos, y Deluge descarta las alertas del torrent (`metadata_received`, `torrent_finished`, `torrent_resumed`). Síntomas: tamaño total 0, sin lista de ficheros y sin `.torrent` en `/config/state`.

Reproducido con libtorrent 2.0.11 en sesiones aparte: el hash cambia con un torrent híbrido y no con uno solo v1.

Imagen: `linuxserver/deluge:2.2.0` → `2.2.0-libtorrentv1`. Se puede volver a la normal cuando se cierre el issue de Deluge.

Antes del cambio se hizo una copia de `/config`, ya borrada (ver Implementation Notes).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Deluge corre con libtorrent 1.2
- [x] #2 Los 355 torrents que ya estaban siguen cargados y sin errores
- [x] #3 Un magnet híbrido termina y queda marcado como completado
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
- Desplegado el 22-12-2026 en la PR #573. Solo cambia la imagen de Deluge, que pasa a libtorrent 1.2.20.
- Los torrents que ya estaban cargaron sin recomprobación masiva. Al día siguiente Deluge llevaba 12 h sin reinicios ni errores, con 358 torrents y ninguno con tamaño 0.
- El magnet híbrido que se había atascado recibió los metadatos, se verificó y quedó completado al reanudarlo. Sus datos ya estaban en disco: no se ha probado una descarga híbrida desde cero.
- La película se importó a mano en Radarr. Desde entonces Radarr y Sonarr han importado solos otras descargas.
- La copia previa de `/config` se borró el 23-12-2026, tras comprobar que todo seguía bien.
- Durante el despliegue coincidieron unos instantes el pod viejo y el nuevo sobre el mismo `/config`, sin daños visibles. Pasar el Deployment a `Recreate` lo evitaría; queda fuera de esta tarea.
<!-- SECTION:NOTES:END -->
