---
title: "Defaults F08 - Zona horaria de la conexión de grimmory"
status: To Do
priority: 3
labels: [grimmory, bug]
parent: "[[Aplicar la auditoría de defaults por fases]]"
dependencies: ["[[Defaults F07 - Claves JWT y proxies de wger]]"]
references: ["[[Auditoría de configuración frente a los defaults]]"]
created_date: 2026-12-08 14:30
ordinal: 8
---

## Description

## 📌 TLDR

Sustituir `DATABASE_URL` por `DATABASE_HOST` + `DATABASE_NAME` en grimmory.

## 🎯 Contexto funcional

Problema real 6: nuestro `DATABASE_URL` pierde `connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true` de upstream.

## ⚙️ Contexto técnico

- `lib/media/grimmory/grimmory.libsonnet`. Comparar timestamps (subidas, progreso de lectura) antes/después.

## Acceptance Criteria

- [ ] #1 grimmory conecta con `DATABASE_HOST`/`DATABASE_NAME`
- [ ] #2 Timestamps correctos antes y después del cambio
- [ ] #3 Pods afectados Ready y sin errores nuevos en Loki tras cada despliegue
- [ ] #4 Hallazgos marcados como aplicados/descartados en el informe de auditoría

## Implementation Plan

## Implementation Notes
