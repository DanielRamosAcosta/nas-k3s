---
id: NASKS-127
title: Aplicar la auditoría de defaults por fases
status: Done
assignee: []
created_date: 2026-12-08 14:30
labels:
  - defaults
  - audit
dependencies: []
references:
  - doc-8
priority: low
ordinal: 0
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Aplicar por fases los hallazgos de la auditoría de configuración frente a los defaults, de más a menos asequible, con despliegue y prueba entre fases.

## 🎯 Contexto funcional

La auditoría encontró configuración redundante (A), muerta (C), adaptable (B) y 10 problemas reales. Aplicarlo todo de golpe haría imposible saber qué rompe qué.

## ⚙️ Contexto técnico

Fases (subtareas con `parent`), en orden de `ordinal`:
1. NASKS-128 (Defaults F01 - Valores Helm con render idéntico)
2. NASKS-129 (Defaults F02 - ClusterRole de kube-state-metrics desactualizado)
3. NASKS-130 (Defaults F03 - URL de Argo CD en notificaciones)
   - NASKS-142 (Defaults F03b - Desactivar las notificaciones de Argo CD)
4. NASKS-131 (Defaults F04 - Modos debug en producción)
5. NASKS-132 (Defaults F05 - Opciones redundantes con reinicio)
6. NASKS-133 (Defaults F06 - Opciones muertas)
7. NASKS-134 (Defaults F07 - Claves JWT y proxies de wger)
8. NASKS-135 (Defaults F08 - Zona horaria de la conexión de grimmory)
9. NASKS-136 (Defaults F09 - mautrix-whatsapp como root y registration duplicado)
10. NASKS-137 (Defaults F10 - Versiones sin fijar)
11. NASKS-138 (Defaults F11 - Biblioteca fantasma de Navidrome)
12. NASKS-139 (Defaults F12 - Retención de Loki)
13. NASKS-140 (Defaults F13 - Opciones adaptables)
14. NASKS-141 (Defaults F14 - Migrar Promtail a Alloy)

Fuera de alcance: lo marcado ⚠ (depende de la reorganización del almacenamiento) y las B no recomendadas del informe.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Las 14 fases en `Done`, cada una desplegada y validada antes de la siguiente
- [x] #2 Informe de auditoría actualizado con el estado de cada hallazgo
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
- 14 fases + F03b cerradas (F11 descartada: Navidrome no permite borrar la biblioteca 1). Estado de cada hallazgo en la sección "Estado de aplicación" del informe.
- Fuera de fases: grimmory pasa a uid 1000 y sftpgo se queda en root con capacidades recortadas (el B de sftpgo era incorrecto).
- Revertido: el cambio de montajes de node-exporter (F13) por perder las series de throttling de CPU.

- 2026-12-08: aplicadas F01–F14 (detalle por fase en "Estado de aplicación" del informe). Siguen en `In Progress` F09 (pendiente de un mensaje real de WhatsApp) y F14 (residual aceptable: una hora del journal duplicada en Loki durante la migración). La tarea padre sigue abierta hasta cerrarlas.
<!-- SECTION:NOTES:END -->
