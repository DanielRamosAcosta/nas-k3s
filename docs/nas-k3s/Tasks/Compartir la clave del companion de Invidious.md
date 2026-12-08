---
title: "Compartir la clave del companion de Invidious"
status: In Progress
priority: 3
labels: [invidious, secrets, refactor]
parent:
references: []
created_date: 2026-12-08 10:00
---

## Description

## 📌 TLDR

El companion lee `SERVER_SECRET_KEY` de `invidious-sealed-secret` (clave `INVIDIOUS_COMPANION_KEY`) en lugar de tener su propia copia sellada.

## 🎯 Contexto funcional

Invidious y su companion se autentican con la misma clave, hoy sellada dos veces (`INVIDIOUS_COMPANION_KEY` en `invidious-sealed-secret` y `SERVER_SECRET_KEY` en `invidious-companion-sealed-secret`). Duplicarla obliga a rotarla en dos sitios y permite que se desincronicen.

## ⚙️ Contexto técnico

- Ambos viven en el namespace `media`, así que el companion puede leer el Secret de Invidious directamente.
- `lib/media/invidious/invidious.libsonnet`: `u.envVars.fromSealedSecretKey('SERVER_SECRET_KEY', self.sealedSecret, 'INVIDIOUS_COMPANION_KEY')` en el contenedor `invidious-companion`; se elimina `companion_sealed_secret`.
- `invidious.secrets.json`: se elimina la entrada `companion`.

## Acceptance Criteria

- [ ] #1 Verificado (por hash, sin imprimir valores) que las dos claves tienen el mismo valor
- [ ] #2 El companion lee `SERVER_SECRET_KEY` de `invidious-sealed-secret`/`INVIDIOUS_COMPANION_KEY`; `invidious-companion-sealed-secret` y su entrada en `invidious.secrets.json` eliminados
- [ ] #3 Tras el despliegue el companion arranca y un vídeo se reproduce en Invidious a través del companion

## Implementation Plan

1. Comparar `sha256` de `INVIDIOUS_COMPANION_KEY` (`invidious-sealed-secret`) y `SERVER_SECRET_KEY` (`invidious-companion-sealed-secret`) en los Secrets descifrados: coinciden y ninguno está vacío. El secreto del companion solo contenía `SERVER_SECRET_KEY`.
2. Cambiar el env del companion a `secretKeyRef` y borrar el SealedSecret del companion y su entrada en el JSON.
3. Desplegar; ArgoCD poda el SealedSecret (y con él el Secret).

## Implementation Notes
