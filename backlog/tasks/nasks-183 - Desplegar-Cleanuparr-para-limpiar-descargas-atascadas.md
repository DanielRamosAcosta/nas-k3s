---
id: NASKS-183
title: Desplegar Cleanuparr para limpiar descargas atascadas
status: Done
assignee: []
created_date: 2026-12-20 19:30
labels:
  - arr
  - deluge
  - new-service
dependencies: []
references:
  - https://github.com/Cleanuparr/Cleanuparr
  - https://cleanuparr.github.io/docs/
  - NASKS-182
priority: medium
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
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
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Cleanuparr desplegado en `arr`, conectado a Radarr, Sonarr, Lidarr y Deluge
- [x] #2 Queue Cleaner activo: elimina los atascados y lentos de verdad, los bloquea y busca otra versión, tras revisar antes el dry-run
- [x] #3 La cola actual de Deluge queda sin torrents muertos
- [x] #4 Documentado en la app (KDoc) y en la tarea qué configuración vive en su BD y no en git
<!-- AC:END -->

## Definition of Done
<!-- DOD:BEGIN -->
- [x] #1 desplegar con /deploy
<!-- DOD:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. `Images.CLEANUPARR`, `object Cleanuparr` en `namespaces/arr/cleanuparr/`, añadirlo a `Main.kt`.
2. synth, spotless, detekt/test y golden master (solo diff en `cleanuparr`).
3. `/deploy`.
4. Configurar por la API desde el pod (claves leídas dentro de los pods), en dry-run.
5. Revisar en Loki lo que borraría, ajustar y activar.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
- Desplegado en la PR #544. Configuración hecha por la API desde dentro del pod (`X-Api-Key` leída de `/config/users.db`, nunca impresa). Toda vive en la SQLite de `/data/cleanuparr`, fuera de git:
  - Usuario `dani` con 2FA.
  - Instancias: Radarr (`radarr.arr.svc.cluster.local:7878`, v6), Sonarr (`:8989`, v4), Lidarr (`:8686`, v3).
  - Cliente Deluge `http://deluge.arr.svc.cluster.local:8112` (contraseña copiada de la BD de Radarr sin pasar por el contexto).
  - Queue Cleaner cada 5 min. Regla de atascados «Atascados»: 6 strikes, públicos, 0–100 %, reset al progresar. Regla de lentos «Lentos»: 12 strikes, <10 KB/s. Failed import: 3 strikes, `patternMode: Exclude`. Errored: 3 strikes.
  - Seeker: búsqueda de reemplazo activa, búsqueda proactiva desactivada. Download Cleaner y Malware Blocker desactivados.
- Fuera de Cleanuparr y de git: Deluge `max_active_limit: -1` (`core.conf`).
- Dry-run del 20-12 (20:35–22:30): 67 descargas marcadas (60 atascadas, 1 lenta, 6 importaciones fallidas). Las importaciones fallidas eran samples, baja calidad, episodio ausente, dos episodios que Sonarr no podía importar solo y The Odyssey (2026) en 4K, que Radarr rechaza como no-mejora frente al WEB-DL 1080p (perfil de calidad, aparte). Ninguna por rutas.
- Dry-run desactivado a las 22:33. Los strikes del dry-run no cuentan: empiezan de cero. A las 23:00 borró 67 (61 atascadas, 6 importaciones fallidas); ninguno de esos hashes sigue en Deluge. Deluge queda con 318 torrents: 17 descargando (todos con progreso), 149 en cola completos y 152 sembrando.
- Pendiente opcional: Malware Blocker cuando Queue Cleaner lleve unos días estable.
<!-- SECTION:NOTES:END -->
