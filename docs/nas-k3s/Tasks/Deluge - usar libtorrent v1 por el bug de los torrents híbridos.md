---
title: "Deluge - usar libtorrent v1 por el bug de los torrents híbridos"
status: In Progress
priority: 1
labels:
  - arr
  - bug
parent:
references:
  - https://github.com/deluge-torrent/deluge/issues/4027
created_date: 2026-12-22 23:57
---

## Description

## 📌 TLDR

Los magnets de torrents híbridos (v1+v2) se descargan enteros en Deluge pero nunca terminan, y Radarr/Sonarr no los importan. Se cambia la imagen a la variante con libtorrent 1.2, que no usa hashes v2.

## 🎯 Contexto funcional

Una película pedida en Seerr se quedó al 100 % en «Downloading» y hubo que importarla a mano. Le pasaría a cualquier magnet híbrido.

## ⚙️ Contexto técnico

Deluge 2.2.0 indexa los torrents por `info_hash()`. Con libtorrent 2, en un magnet híbrido ese valor pasa del hash v1 al v2 truncado al llegar los metadatos, y Deluge descarta las alertas del torrent (`metadata_received`, `torrent_finished`, `torrent_resumed`). Síntomas: tamaño total 0, sin lista de ficheros y sin `.torrent` en `/config/state`.

Reproducido con libtorrent 2.0.11 en sesiones aparte: el hash cambia con un torrent híbrido y no con uno solo v1.

Imagen: `linuxserver/deluge:2.2.0` → `2.2.0-libtorrentv1`. Se puede volver a la normal cuando se cierre el issue de Deluge.

Copia previa de `/config`: `/data/deluge/pre-libtorrentv1-20261222.tgz`.

## Acceptance Criteria

- [ ] #1 Deluge corre con libtorrent 1.2
- [ ] #2 Los 355 torrents que ya estaban siguen cargados y sin errores
- [ ] #3 Un magnet híbrido termina y queda marcado como completado

## Implementation Plan

## Implementation Notes
