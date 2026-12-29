---
id: NASKS-120
title: Simplificar cómo recibe Invidious su configuración
status: Done
assignee: []
created_date: 2026-12-06 22:45
labels:
  - invidious
  - refactor
dependencies: []
priority: low
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Montar el `config.json` renderizado directamente en la ruta por defecto de Invidious (`/invidious/config/config.yml`) y quitar el `sh -c` que lo pasaba por `INVIDIOUS_CONFIG`.

## 🎯 Contexto funcional

El contenedor `invidious` sobrescribe el comando de la imagen solo para meter el fichero en una variable de entorno. Invidious lee por defecto `/invidious/config/config.yml` y JSON es YAML válido, así que el wrapper sobra.

## ⚙️ Contexto técnico

- `lib/media/invidious/invidious.libsonnet`: quitar `withCommand` del contenedor `invidious`; montar `rendered` (subPath `config.json`, read-only) en `/invidious/config/config.yml`.
- Sin cambios en la plantilla, el ConfigMap `config-json`, el init container `render-config` ni sus variables.
- Comprobar en la imagen la ruta por defecto y que no haya otra config con prioridad (`INVIDIOUS_CONFIG`, `INVIDIOUS_CONFIG_FILE`, variables `INVIDIOUS_*`).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 El contenedor `invidious` arranca con el comando de la imagen
- [x] #2 La config renderizada se monta read-only en `/invidious/config/config.yml`; plantilla, ConfigMap y `render-config` sin cambios
- [x] #3 Verificado en la imagen que esa es la ruta por defecto y que nada tiene prioridad sobre ella
- [x] #4 Tras el despliegue Invidious arranca, conecta con Postgres sin errores en Loki y la reproducción vía companion funciona
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Verificado en la imagen `quay.io/invidious/invidious:2.20261114.0`: `ENTRYPOINT ["/sbin/tini","--"]`, `CMD ["/invidious/invidious"]`, `WorkingDir /invidious`, sin variables `INVIDIOUS_*`. En `src/invidious/config.cr` (tag `v2.20261114.0`), `Config.load` usa `INVIDIOUS_CONFIG` (YAML inline) si existe; si no, lee `INVIDIOUS_CONFIG_FILE` o, por defecto, `config/config.yml` (relativo al WorkingDir → `/invidious/config/config.yml`). Después aplica las sobrescrituras `INVIDIOUS_<OPCIÓN>` de primer nivel. El contenedor no define ninguna de esas variables.
2. Quitar `withCommand` y montar `rendered`/`config.json` read-only en `/invidious/config/config.yml`.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
- Desplegado en #398 (`5e9eedd`). Pod nuevo sin `command`, con `rendered/config.json` montado read-only en `/invidious/config/config.yml`, 0 reinicios.
- Loki: "Invidious is ready to lead", el job `ClearExpiredItems` (acceso a BD) termina bien y no hay errores de Postgres. Los fallos de `InstanceListRefreshJob` (parseo de la lista de instancias públicas) ya existían con el pod anterior.
- Reproducción: `/latest_version?id=…&itag=18&local=true` → 302 a `/companion/latest_version` → 206 `video/mp4` (MP4 válido). En los logs del companion, `POST /companion/youtubei/v1/player` 200 y `/companion/videoplayback` 206.
- Aparte: `/api/v1/videos/jNQXAC9IVRw` devuelve 200 con cuerpo vacío por una excepción al parsear los storyboards de ese vídeo concreto (`video_json.cr:19`). Otros vídeos (trending, `dQw4w9WgXcQ`) responden bien. No depende de cómo se carga la config: el mismo texto llega al mismo `Config.from_yaml`.
<!-- SECTION:NOTES:END -->
