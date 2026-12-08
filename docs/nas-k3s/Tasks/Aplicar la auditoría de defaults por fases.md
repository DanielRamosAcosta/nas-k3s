---
title: "Aplicar la auditoría de defaults por fases"
status: Done
priority: 3
labels: [defaults, audit]
parent:
dependencies: []
references: ["[[Auditoría de configuración frente a los defaults]]"]
created_date: 2026-12-08 14:30
ordinal: 0
---

## Description

## 📌 TLDR

Aplicar por fases los hallazgos de la auditoría de configuración frente a los defaults, de más a menos asequible, con despliegue y prueba entre fases.

## 🎯 Contexto funcional

La auditoría encontró configuración redundante (A), muerta (C), adaptable (B) y 10 problemas reales. Aplicarlo todo de golpe haría imposible saber qué rompe qué.

## ⚙️ Contexto técnico

Fases (subtareas con `parent`), en orden de `ordinal`:
1. [[Defaults F01 - Valores Helm con render idéntico]]
2. [[Defaults F02 - ClusterRole de kube-state-metrics desactualizado]]
3. [[Defaults F03 - URL de Argo CD en notificaciones]]
   - [[Defaults F03b - Desactivar las notificaciones de Argo CD]]
4. [[Defaults F04 - Modos debug en producción]]
5. [[Defaults F05 - Opciones redundantes con reinicio]]
6. [[Defaults F06 - Opciones muertas]]
7. [[Defaults F07 - Claves JWT y proxies de wger]]
8. [[Defaults F08 - Zona horaria de la conexión de grimmory]]
9. [[Defaults F09 - mautrix-whatsapp como root y registration duplicado]]
10. [[Defaults F10 - Versiones sin fijar]]
11. [[Defaults F11 - Biblioteca fantasma de Navidrome]]
12. [[Defaults F12 - Retención de Loki]]
13. [[Defaults F13 - Opciones adaptables]]
14. [[Defaults F14 - Migrar Promtail a Alloy]]

Fuera de alcance: lo marcado ⚠ (depende de la reorganización del almacenamiento) y las B no recomendadas del informe.

## Acceptance Criteria

- [x] #1 Las 14 fases en `Done`, cada una desplegada y validada antes de la siguiente
- [x] #2 Informe de auditoría actualizado con el estado de cada hallazgo

## Implementation Plan

## Implementation Notes

- 14 fases + F03b cerradas (F11 descartada: Navidrome no permite borrar la biblioteca 1). Estado de cada hallazgo en la sección "Estado de aplicación" del informe.
- Fuera de fases: grimmory pasa a uid 1000 y sftpgo se queda en root con capacidades recortadas (el B de sftpgo era incorrecto).
- Revertido: el cambio de montajes de node-exporter (F13) por perder las series de throttling de CPU.

- 2026-12-08: aplicadas F01–F14 (detalle por fase en "Estado de aplicación" del informe). Siguen en `In Progress` F09 (pendiente de un mensaje real de WhatsApp) y F14 (residual aceptable: una hora del journal duplicada en Loki durante la migración). La tarea padre sigue abierta hasta cerrarlas.
