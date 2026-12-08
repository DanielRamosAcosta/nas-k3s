---
title: "Defaults F07 - Claves JWT y proxies de wger"
status: To Do
priority: 2
labels: [wger, bug, auth]
parent: "[[Aplicar la auditoría de defaults por fases]]"
dependencies: ["[[Defaults F06 - Opciones muertas]]"]
references: ["[[Auditoría de configuración frente a los defaults]]"]
created_date: 2026-12-08 14:30
ordinal: 7
---

## Description

## 📌 TLDR

Configurar `JWT_PRIVATE_KEY`/`JWT_PUBLIC_KEY` en wger, retirar `SIGNING_KEY` y revisar `NUMBER_OF_PROXIES`.

## 🎯 Contexto funcional

Problema real 3: wger 2.7 ya no lee `SIGNING_KEY`; sin las claves JWT la autenticación por token puede no funcionar (app móvil). Además hay dos saltos de proxy (Traefik + nginx) y `NUMBER_OF_PROXIES=1`.

## ⚙️ Contexto técnico

- Confirmar primero en Loki el aviso de JWT.
- Generar el par de claves redirigiendo a fichero y sellarlo sin que pase por el contexto (`encrypt-secret.sh`).
- `lib/business/wger/wger.libsonnet`, `wger.secrets.json`.

## Acceptance Criteria

- [ ] #1 Aviso de JWT confirmado (o descartado) en Loki
- [ ] #2 Claves JWT selladas y desplegadas; `SIGNING_KEY` retirado
- [ ] #3 Login de la app/API por token funciona
- [ ] #4 `NUMBER_OF_PROXIES` correcto y la IP real del cliente aparece en wger
- [ ] #5 Pods afectados Ready y sin errores nuevos en Loki tras cada despliegue
- [ ] #6 Hallazgos marcados como aplicados/descartados en el informe de auditoría

## Implementation Plan

## Implementation Notes
