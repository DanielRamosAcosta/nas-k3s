---
title: "Desplegar Cleanuparr para limpiar descargas atascadas"
status: In Progress
priority: 2
labels:
  - arr
  - deluge
  - new-service
parent:
references:
  - https://github.com/Cleanuparr/Cleanuparr
  - https://cleanuparr.github.io/docs/
  - "[[Metadatos de Radarr se saltan el proxy de LaLiga]]"
created_date: 2026-12-20 19:30
---

## Description

## 📌 TLDR

Desplegar Cleanuparr para que las descargas atascadas o muertas salgan solas de la cola de Deluge y de los *arr, se bloqueen y se busque otra versión.

## 🎯 Contexto funcional

El 20-12-2026 Wildwood quedó en `Queued` en Deluge (puesto 239 de 331): `max_active_limit: 50` estaba lleno de torrents muertos (0 seeds, disponibilidad 0,00: episodios sueltos de Steven Universe, Anatomía de Grey, un «Example File»…). Radarr y Sonarr no tratan como fallo un torrent parado sin seeds, así que nada los saca, y ya se había limpiado la cola a mano antes. Se quitó el límite (`max_active_limit: -1`, en `core.conf`, fuera de git) para desbloquear; Cleanuparr ataja la causa.

## ⚙️ Contexto técnico

- Elegido frente a Decluttarr (solo qBittorrent; ElfHosted lo sustituyó por Cleanuparr) y ArrStalledHandler (script, qBittorrent). Cleanuparr: ★2,8k, release v2.11.3 (29-11-2026), soporta Deluge.
- Imagen `ghcr.io/cleanuparr/cleanuparr`, puerto 11011, `/config` (SQLite, logs, `cleanuparr.json`), `GET /health`. Entrypoint como root con `PUID`/`PGID`.
- Toda la configuración (instancias de *arr, Deluge, reglas de Queue Cleaner) vive en su BD y se hace por la UI o la API: no es declarable en Kotlin (como los perfiles de idioma de Bazarr).
- Con Deluge: stalled = velocidad 0 (no hay estado nativo), slow, failed import y errored; «stuck downloading metadata» no aplica, pero sin metadatos la velocidad es 0. Strikes → al máximo, quita la descarga, la bloquea en el *arr y busca otra.
- Diseño: patrón de Bazarr, Service interno sin IngressRoute, SQLite en `AppData`, sin montar la biblioteca. Arranque en dry-run para revisar qué borraría antes de activarlo.

## Acceptance Criteria

- [ ] #1 Cleanuparr desplegado en `arr`, conectado a Radarr, Sonarr, Lidarr y Deluge
- [ ] #2 Queue Cleaner activo: elimina los atascados y lentos de verdad, los bloquea y busca otra versión, tras revisar antes el dry-run
- [ ] #3 La cola actual de Deluge queda sin torrents muertos
- [ ] #4 Documentado en la app (KDoc) y en la tarea qué configuración vive en su BD y no en git

## Definition of Done

- [ ] #1 desplegar con /deploy

## Implementation Plan

1. `Images.CLEANUPARR`, `object Cleanuparr` en `namespaces/arr/cleanuparr/`, añadirlo a `Main.kt`.
2. synth, spotless, detekt/test y golden master (solo diff en `cleanuparr`).
3. `/deploy`.
4. Configurar por la API desde el pod (claves leídas dentro de los pods), en dry-run.
5. Revisar en Loki lo que borraría, ajustar y activar.

## Implementation Notes
