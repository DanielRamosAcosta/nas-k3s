---
title: "Defaults F09 - mautrix-whatsapp como root y registration duplicado"
status: To Do
priority: 2
labels: [mautrix, matrix, security]
parent: "[[Aplicar la auditoría de defaults por fases]]"
dependencies: ["[[Defaults F08 - Zona horaria de la conexión de grimmory]]"]
references: ["[[Auditoría de configuración frente a los defaults]]"]
created_date: 2026-12-08 14:30
ordinal: 9
---

## Description

## 📌 TLDR

Hacer que el bridge corra con su uid 1337 y dejar una única fuente del registration.

## 🎯 Contexto funcional

Problema real 5: nuestro `command` se salta el `su-exec` de la imagen (corre como root, contra la regla `runAsUser`); hay dos copias del registration que pueden divergir y el comentario "single source of truth" es falso.

## ⚙️ Contexto técnico

- `lib/communications/mautrix-whatsapp/*`, `lib/communications/synapse/*`.
- Decidir la fuente única del registration y quitar `-r`, el montaje, su ConfigMap y su `envsubst` (C de la auditoría).
- Revisar el owner del hostPath de datos (chown manual si hace falta).

## Acceptance Criteria

- [ ] #1 El bridge corre como uid 1337
- [ ] #2 Una sola fuente del registration; el comentario corregido
- [ ] #3 Mensajes de WhatsApp siguen llegando a Matrix tras el cambio
- [ ] #4 Pods afectados Ready y sin errores nuevos en Loki tras cada despliegue
- [ ] #5 Hallazgos marcados como aplicados/descartados en el informe de auditoría

## Implementation Plan

## Implementation Notes
