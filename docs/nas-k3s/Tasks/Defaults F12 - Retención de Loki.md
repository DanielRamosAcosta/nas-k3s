---
title: "Defaults F12 - Retención de Loki"
status: To Do
priority: 2
labels: [loki, monitoring]
parent: "[[Aplicar la auditoría de defaults por fases]]"
dependencies: ["[[Defaults F11 - Biblioteca fantasma de Navidrome]]"]
references: ["[[Auditoría de configuración frente a los defaults]]"]
created_date: 2026-12-08 14:30
ordinal: 12
---

## Description

## 📌 TLDR

Decidir la retención de Loki y aplicarla: activarla en el compactor o quitar `retention_period`.

## 🎯 Contexto funcional

Problema real 2: `retention_period: 168h` no hace nada sin `compactor.retention_enabled`; hay logs desde 2026-10-01. Activarla borra todo lo anterior al periodo elegido.

## ⚙️ Contexto técnico

- `lib/monitoring/loki/loki.config.yml`: `compactor.retention_enabled` + `delete_request_store` (o quitar la línea).
- Revisar espacio en disco antes y después.

## Acceptance Criteria

- [ ] #1 Decisión del usuario sobre el periodo de retención
- [ ] #2 Configuración aplicada y compactor borrando lo antiguo (o línea eliminada)
- [ ] #3 Consultas recientes en Loki siguen funcionando
- [ ] #4 Pods afectados Ready y sin errores nuevos en Loki tras cada despliegue
- [ ] #5 Hallazgos marcados como aplicados/descartados en el informe de auditoría

## Implementation Plan

## Implementation Notes
