---
title: "Defaults F13 - Opciones adaptables"
status: To Do
priority: 3
labels: [defaults]
parent: "[[Aplicar la auditoría de defaults por fases]]"
dependencies: ["[[Defaults F12 - Retención de Loki]]"]
references: ["[[Auditoría de configuración frente a los defaults]]"]
created_date: 2026-12-08 14:30
ordinal: 13
---

## Description

## 📌 TLDR

Aplicar las B que merecen la pena, una PR por servicio con verificación previa y posterior.

## 🎯 Contexto funcional

Requieren cambiar algo nuestro (ruta, uid…) para usar el default. Excluidas las ⚠ de reorganización del almacenamiento y las no recomendadas del informe.

## ⚙️ Contexto técnico

- immich: quitar `machineLearning` entero (default `http://immich-machine-learning:3003`). Prueba: búsqueda inteligente.
- minecraft-backup: `args: ['now']`, sin `BACKUP_INTERVAL`/`INITIAL_DELAY`. Prueba: backup restic.
- grafana: datasources en `/etc/grafana/provisioning/datasources`, sin `GF_PATHS_PROVISIONING`. Prueba: UIDs intactos (MCP `P8E80F9AEF21F6940`).
- beets: `/data/beets/data` en `/config`, renombrar `musiclibrary.blb` → `library.db` con el pod parado.
- mc-router: uid 65532 de la imagen. Prueba: conexión al servidor.
- node-exporter: solo `/`→`/host` + `--path.rootfs`. Prueba: series `node_*` antes/después.

## Acceptance Criteria

- [ ] #1 Cada cambio con su verificación previa y posterior registrada
- [ ] #2 Pasos manuales en el NAS (beets) documentados
- [ ] #3 Pods afectados Ready y sin errores nuevos en Loki tras cada despliegue
- [ ] #4 Hallazgos marcados como aplicados/descartados en el informe de auditoría

## Implementation Plan

## Implementation Notes
