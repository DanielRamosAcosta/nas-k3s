---
title: "Simplificar cómo recibe Invidious su configuración"
status: In Progress
priority: 3
labels: [invidious, refactor]
parent:
references: []
created_date: 2026-12-06 22:45
---

## Description

## 📌 TLDR

Montar el `config.json` renderizado directamente en la ruta por defecto de Invidious (`/invidious/config/config.yml`) y quitar el `sh -c` que lo pasaba por `INVIDIOUS_CONFIG`.

## 🎯 Contexto funcional

El contenedor `invidious` sobrescribe el comando de la imagen solo para meter el fichero en una variable de entorno. Invidious lee por defecto `/invidious/config/config.yml` y JSON es YAML válido, así que el wrapper sobra.

## ⚙️ Contexto técnico

- `lib/media/invidious/invidious.libsonnet`: quitar `withCommand` del contenedor `invidious`; montar `rendered` (subPath `config.json`, read-only) en `/invidious/config/config.yml`.
- Sin cambios en la plantilla, el ConfigMap `config-json`, el init container `render-config` ni sus variables.
- Comprobar en la imagen la ruta por defecto y que no haya otra config con prioridad (`INVIDIOUS_CONFIG`, `INVIDIOUS_CONFIG_FILE`, variables `INVIDIOUS_*`).

## Acceptance Criteria

- [ ] #1 El contenedor `invidious` arranca con el comando de la imagen
- [ ] #2 La config renderizada se monta read-only en `/invidious/config/config.yml`; plantilla, ConfigMap y `render-config` sin cambios
- [ ] #3 Verificado en la imagen que esa es la ruta por defecto y que nada tiene prioridad sobre ella
- [ ] #4 Tras el despliegue Invidious arranca, conecta con Postgres sin errores en Loki y la reproducción vía companion funciona

## Implementation Plan

1. Verificado en la imagen `quay.io/invidious/invidious:2.20261114.0`: `ENTRYPOINT ["/sbin/tini","--"]`, `CMD ["/invidious/invidious"]`, `WorkingDir /invidious`, sin variables `INVIDIOUS_*`. En `src/invidious/config.cr` (tag `v2.20261114.0`), `Config.load` usa `INVIDIOUS_CONFIG` (YAML inline) si existe; si no, lee `INVIDIOUS_CONFIG_FILE` o, por defecto, `config/config.yml` (relativo al WorkingDir → `/invidious/config/config.yml`). Después aplica las sobrescrituras `INVIDIOUS_<OPCIÓN>` de primer nivel. El contenedor no define ninguna de esas variables.
2. Quitar `withCommand` y montar `rendered`/`config.json` read-only en `/invidious/config/config.yml`.

## Implementation Notes
