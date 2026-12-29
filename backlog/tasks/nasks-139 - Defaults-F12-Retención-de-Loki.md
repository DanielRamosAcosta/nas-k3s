---
id: NASKS-139
title: Defaults F12 - Retención de Loki
status: Done
assignee: []
created_date: 2026-12-08 14:30
labels:
  - loki
  - monitoring
dependencies:
  - NASKS-138
references:
  - doc-8
parent_task_id: NASKS-127
priority: medium
ordinal: 12
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Decidir la retención de Loki y aplicarla: activarla en el compactor o quitar `retention_period`.

## 🎯 Contexto funcional

Problema real 2: `retention_period: 168h` no hace nada sin `compactor.retention_enabled`; hay logs desde 2026-10-01. Activarla borra todo lo anterior al periodo elegido.

## ⚙️ Contexto técnico

- `lib/monitoring/loki/loki.config.yml`: `compactor.retention_enabled` + `delete_request_store` (o quitar la línea).
- Revisar espacio en disco antes y después.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Decisión del usuario sobre el periodo de retención
- [x] #2 Configuración aplicada y compactor borrando lo antiguo (o línea eliminada)
- [x] #3 Consultas recientes en Loki siguen funcionando
- [x] #4 Pods afectados Ready y sin errores nuevos en Loki tras cada despliegue
- [x] #5 Hallazgos marcados como aplicados/descartados en el informe de auditoría
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Retención de 30 días (decisión del usuario): `compactor.retention_enabled: true`, `delete_request_store: filesystem` y `limits_config.retention_period: 720h` (claves comprobadas en `configuration.md@v3.7.11`).
2. Medir `/data/loki/data` antes y después, comprobar `/config`, los marcadores del compactor y que las consultas recientes siguen funcionando.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
- PR #424 (`5df3693`).
- `/config` efectivo: `retention_enabled: true`, `delete_request_store: filesystem`, `retention_period: 30d`, `working_directory: /var/lib/loki/compactor` (derivado de `common.path_prefix`). `/ready` → `ready`.
- El compactor ya marca chunks para borrar: aparecen ficheros en `compactor/retention/filesystem_2020-08-22/markers/` minutos después del arranque. El log no lo dice porque `log_level: warn`.
- Disco `/data/loki/data`: 23G antes y 23G justo después. El borrado físico llega tras `retention_delete_delay` (2 h por defecto) y no se esperó.
- Consultas recientes vía Grafana/MCP correctas. Solo hubo los `empty ring` transitorios del reinicio; App Synced/Healthy, 0 reinicios.
<!-- SECTION:NOTES:END -->
