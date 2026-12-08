---
title: "Defaults F14 - Migrar Promtail a Alloy"
status: To Do
priority: 3
labels: [monitoring, loki]
parent: "[[Aplicar la auditoría de defaults por fases]]"
dependencies: ["[[Defaults F13 - Opciones adaptables]]"]
references: ["[[Auditoría de configuración frente a los defaults]]"]
created_date: 2026-12-08 14:30
ordinal: 14
---

## Description

## 📌 TLDR

Sustituir Promtail 3.6 (fin de vida desde 2026-03-02) por Grafana Alloy.

## 🎯 Contexto funcional

Problema real 8: Promtail ya no recibe soporte. Las B de promtail de la auditoría (`/host/var/log`, clave del ConfigMap) se resuelven aquí.

## ⚙️ Contexto técnico

- Nuevo `lib/monitoring/alloy/` con la misma recogida (pods, etiquetas `namespace`/`pod`/`container`/`service_name`).
- Evitar la duplicación de ingesta al releer los logs (posición inicial).
- Retirar `lib/monitoring/promtail/`.

## Acceptance Criteria

- [ ] #1 Alloy recoge los logs de todos los pods con las mismas etiquetas
- [ ] #2 Sin duplicados ni huecos en Loki durante el cambio
- [ ] #3 Promtail retirado
- [ ] #4 Pods afectados Ready y sin errores nuevos en Loki tras cada despliegue
- [ ] #5 Hallazgos marcados como aplicados/descartados en el informe de auditoría

## Implementation Plan

## Implementation Notes
