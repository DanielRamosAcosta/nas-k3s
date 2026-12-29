---
id: NASKS-123
title: Compartir la clave del companion de Invidious
status: Done
assignee: []
created_date: 2026-12-08 10:00
labels:
  - invidious
  - secrets
  - refactor
dependencies: []
priority: low
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

El companion lee `SERVER_SECRET_KEY` de `invidious-sealed-secret` (clave `INVIDIOUS_COMPANION_KEY`) en lugar de tener su propia copia sellada.

## 🎯 Contexto funcional

Invidious y su companion se autentican con la misma clave, hoy sellada dos veces (`INVIDIOUS_COMPANION_KEY` en `invidious-sealed-secret` y `SERVER_SECRET_KEY` en `invidious-companion-sealed-secret`). Duplicarla obliga a rotarla en dos sitios y permite que se desincronicen.

## ⚙️ Contexto técnico

- Ambos viven en el namespace `media`, así que el companion puede leer el Secret de Invidious directamente.
- `lib/media/invidious/invidious.libsonnet`: `u.envVars.fromSealedSecretKey('SERVER_SECRET_KEY', self.sealedSecret, 'INVIDIOUS_COMPANION_KEY')` en el contenedor `invidious-companion`; se elimina `companion_sealed_secret`.
- `invidious.secrets.json`: se elimina la entrada `companion`.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Verificado (por hash, sin imprimir valores) que las dos claves tienen el mismo valor
- [x] #2 El companion lee `SERVER_SECRET_KEY` de `invidious-sealed-secret`/`INVIDIOUS_COMPANION_KEY`; `invidious-companion-sealed-secret` y su entrada en `invidious.secrets.json` eliminados
- [x] #3 Tras el despliegue el companion arranca y un vídeo se reproduce en Invidious a través del companion
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Comparar `sha256` de `INVIDIOUS_COMPANION_KEY` (`invidious-sealed-secret`) y `SERVER_SECRET_KEY` (`invidious-companion-sealed-secret`) en los Secrets descifrados: coinciden y ninguno está vacío. El secreto del companion solo contenía `SERVER_SECRET_KEY`.
2. Cambiar el env del companion a `secretKeyRef` y borrar el SealedSecret del companion y su entrada en el JSON.
3. Desplegar; ArgoCD poda el SealedSecret (y con él el Secret).
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
- Desplegado en #404 (`23ad607`). ArgoCD podó `invidious-companion-sealed-secret` (y su Secret). Pod `invidious-companion-698d9458db-248rx` Running con `SERVER_SECRET_KEY` ← `invidious-sealed-secret`/`INVIDIOUS_COMPANION_KEY`; comprobado por hash que el companion usa la misma clave que Invidious.
- Autenticación OK: Invidious → `POST /companion/youtubei/v1/player` 200.
- Justo tras el arranque la reproducción dio 500/503 ("Companion is starting. Please wait until a valid potoken is found"): el companion nuevo tardó ~2 min en conseguir un PO token, porque YouTube responde 403 a parte de las validaciones (el pod anterior ya fallaba ~40 validaciones/hora pero conservaba un token válido). Le pasará a cualquier reinicio del companion, no a este cambio. Desde las 12:15 UTC: API `/api/v1/videos/dQw4w9WgXcQ` 200 (26 adaptativos), `/watch` 200 y `/latest_version` → `/companion` → 206 `video/mp4`.
- **Fuga detectada (anterior al cambio):** el companion imprime su configuración al arrancar, incluido `secret_key` en claro → la clave está en Loki (14 líneas en 30 días, 7 pods). Recomendado rotarla (ahora vive en un solo SealedSecret) y evitar ese log.
<!-- SECTION:NOTES:END -->
