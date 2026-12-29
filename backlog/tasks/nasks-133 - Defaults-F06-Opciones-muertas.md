---
id: NASKS-133
title: Defaults F06 - Opciones muertas
status: Done
assignee: []
created_date: 2026-12-08 14:30
labels:
  - defaults
dependencies:
  - NASKS-132
references:
  - doc-8
parent_task_id: NASKS-127
priority: low
ordinal: 6
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Quitar las opciones C (no las lee la versión actual o no tienen efecto), una PR por servicio.

## 🎯 Contexto funcional

Varias necesitan una prueba propia porque tocan funciones concretas o borran Secrets.

## ⚙️ Contexto técnico

- crowdsec: `MAXMIND_*`, `crowdsec-maxmind-sealed-secret` y claves, `agent.persistentVolume.data` (ArgoCD poda el Secret).
- navidrome: `ND_SPOTIFY_ID/SECRET` (la app ya avisa que las ignora).
- synapse: `data_directory`, `msc3202_device_masquerading`, `form_secret_path` (+ emptyDir `/data` si está vacío).
- couchdb: `require_valid_user`, `[httpd] enable_cors` — probar Obsidian LiveSync.
- loki: `fsGroup` (comprobar owner uid 10001 del hostPath) y bloques comentados. grafana: `maxLines` del DS VictoriaMetrics.
- argocd `redisSecretInit`; traefik `readTimeout` de `web`.
- wger `WGER_INSTANCE`; minecraft-backup `RESTIC_HOSTNAME`→`RESTIC_HOST`.
- `$schema` en configs renderizados (beets, sftpgo), beets `convert.ffmpeg`, comentario de tor-proxy.
- jellyfin: `supplementalGroups`/`fsGroup` — probar transcodificación por hardware.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Una PR por servicio desplegada y probada
- [x] #2 LiveSync de Obsidian y transcodificación HW de Jellyfin verificadas
- [x] #3 Secrets eliminados podados por ArgoCD sin afectar a otras apps
- [x] #4 Pods afectados Ready y sin errores nuevos en Loki tras cada despliegue
- [x] #5 Hallazgos marcados como aplicados/descartados en el informe de auditoría
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Modo rápido pedido por el usuario: las opciones C se agrupan en las mismas 2 PRs que F05, con un commit por servicio, y las pruebas específicas (CouchDB, Jellyfin, crowdsec, navidrome) se hacen tras cada despliegue.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
- PR #418 → `b0bdaa1` y PR #420 → `1bf2469` (commits por servicio en las ramas; el repo solo permite squash).
- Aplicado (C):
  - crowdsec: env `MAXMIND_*`, `crowdsec-maxmind-sealed-secret` y sus claves en `crowdsec.secrets.json` (borradas con jq sin leer valores), y `agent.persistentVolume.data`.
  - argocd `redisSecretInit`; traefik `readTimeout` del entrypoint `web` (se mantiene el de `websecure`).
  - grafana `maxLines` del DS VictoriaMetrics; loki `fsGroup`/`fsGroupChangePolicy` y los bloques comentados (`ruler`, `analytics`). El dir del host `/data/loki/data` es `root:root` con modo 777 (no uid 10001 como suponía el informe): `fsGroup` nunca tuvo efecto sobre el hostPath y Loki escribe gracias al 777.
  - navidrome `ND_SPOTIFY_ID/SECRET` (claves borradas con jq; el Secret descifrado solo tiene ya `ND_LASTFM_*`).
  - synapse `data_directory`, `form_secret_path`, `msc3202_device_masquerading` y el emptyDir `/data` (vacío en el pod en ejecución). La clave `form_secret` queda sin uso en el SealedSecret.
  - couchdb `[chttpd_auth] require_valid_user` y `[httpd] enable_cors`.
  - wger `WGER_INSTANCE`; minecraft-backup `RESTIC_HOSTNAME` → `RESTIC_HOST`.
  - `$schema` ya no se renderiza en beets ni en sftpgo; beets `convert.ffmpeg`; comentario obsoleto de tor-proxy.
  - jellyfin `supplementalGroups`/`fsGroup`.
- Descartado: mautrix registration (→ F09), `retention_period` de Loki (→ F12), clave `SIGNING_KEY` de wger (→ F07), `tolerations` de traefik (C dudosa: red de seguridad).
- Pruebas:
  - CouchDB: `curl` sin credenciales a `https://couchdb.danielramos.me/` → 401 con `WWW-Authenticate: Basic realm="couchdb"`; preflight `OPTIONS` con `Origin: app://obsidian.md` → 204 con las mismas cabeceras CORS que antes (`allow-credentials: true`, `allow-methods: GET, PUT, POST, HEAD, DELETE`, `allow-origin: app://obsidian.md`, `max-age: 3600`). Cabeceras idénticas antes/después.
  - Jellyfin: el pod (root) ve `/dev/dri/renderD128` (`crw-rw-rw- root:303`) con lectura/escritura y `vainfo` carga el driver iHD 25.4.6 con perfiles H264 decode/encode; sin errores de VA-API/QSV en el arranque.
  - Secrets podados: `crowdsec-maxmind-sealed-secret` (SealedSecret y Secret) → `NotFound`; el resto de apps sanas.
  - Pods Ready y Applications `Synced/Healthy`; sin errores nuevos en Loki salvo el ruido de arranque descrito en F05.
<!-- SECTION:NOTES:END -->
